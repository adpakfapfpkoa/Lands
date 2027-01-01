#!/usr/bin/env bash
# Updates Lands to the latest version of Canvas. See LANDS.md
#
#   scripts/update-canvas.sh [ref]       start an update, the default ref is upstream/main
#   scripts/update-canvas.sh --continue  continue after fixing a conflict or compile error
#   scripts/update-canvas.sh --abort     go back to the state before the update
set -euo pipefail
cd "$(dirname "$0")/.."

UPSTREAM_URL="https://github.com/CraftCanvasMC/Canvas.git"
MINECRAFT="canvas-server/src/minecraft/java"
PAPER="paper-server"
FEATURE_DIRS=(canvas-server/minecraft-patches/features canvas-server/paper-patches/features)
STATE="$(git rev-parse --absolute-git-dir)/lands-update"

say() { printf '\n==> %s\n' "$*"; }
die() { printf '\n%s\n' "$*" >&2; exit 1; }
gradle() { ./gradlew --console=plain "$@"; }
# Rebuilding runs git in this repository, which sometimes fails because the index is locked for a moment. Try again then.
rebuild() {
  local log attempt status
  log="$(mktemp)"
  for attempt in 1 2 3 4 5; do
    status=0
    gradle --no-parallel --no-configuration-cache --max-workers=1 "$@" 2>&1 | tee "$log" || status=$?
    if [ "$status" = 0 ] || [ "$attempt" = 5 ] || ! grep -q "index\.lock': File exists" "$log"; then break; fi
    say "The git index was locked, trying again"
    sleep 2
  done
  rm -f "$log"
  return "$status"
}

# Applying patches creates commits in separate repositories, which fails without an identity. Those don't see the one
# configured in this repository only, so always pass it.
GIT_NAME="$(git config user.name || echo Lands)"
GIT_EMAIL="$(git config user.email || echo lands@localhost)"
export GIT_AUTHOR_NAME="${GIT_AUTHOR_NAME:-$GIT_NAME}" GIT_AUTHOR_EMAIL="${GIT_AUTHOR_EMAIL:-$GIT_EMAIL}"
export GIT_COMMITTER_NAME="${GIT_COMMITTER_NAME:-$GIT_NAME}" GIT_COMMITTER_EMAIL="${GIT_COMMITTER_EMAIL:-$GIT_EMAIL}"

if [ -z "${JAVA_HOME:-}" ] && ! command -v java >/dev/null; then
  if [ -x "$HOME/.jdks/jdk-25/bin/java" ]; then
    export JAVA_HOME="$HOME/.jdks/jdk-25"
  else
    die "Java 25 is required, set JAVA_HOME to it"
  fi
fi

# the directories are separate git repositories, but only after patches were applied to them
is_repo() { [ -e "$1/.git" ]; }
has_conflict() { is_repo "$1" && [ -d "$(git -C "$1" rev-parse --absolute-git-dir)/rebase-apply" ]; }

# allows using 'git commit' and 'git am' in there to fix problems
set_identity() {
  local repo
  for repo in "$MINECRAFT" "$PAPER"; do
    if is_repo "$repo" && ! git -C "$repo" config user.email >/dev/null; then
      git -C "$repo" config user.name "$GIT_NAME"
      git -C "$repo" config user.email "$GIT_EMAIL"
    fi
  done
}

# Patches of Lands must be applied after those of Canvas, which may have added some with the same number
renumber_patches() {
  local dir patch name number
  for dir in "${FEATURE_DIRS[@]}"; do
    number=0
    for patch in "$dir"/*.patch; do
      name="$(basename "$patch")"
      case "$name" in *-Lands-*) ;; *) number=$((number > 10#${name%%-*} ? number : 10#${name%%-*})) ;; esac
    done
    # rename in two steps, as the new name of one may be the current name of another one
    for patch in "$dir"/*-Lands-*.patch; do
      [ -e "$patch" ] || continue
      number=$((number + 1))
      name="$(basename "$patch")"
      mv "$patch" "$dir/$(printf '%04d' "$number")-${name#*-}.new"
    done
    for patch in "$dir"/*.patch.new; do
      [ -e "$patch" ] && mv "$patch" "${patch%.new}"
    done
  done
}

apply_patches() {
  renumber_patches
  say "Applying patches"
  echo apply > "$STATE/step"
  local failed=false
  gradle applyAllPatches || failed=true
  set_identity
  if [ "$failed" = true ]; then
    if has_conflict "$MINECRAFT"; then conflict minecraft "$MINECRAFT"; fi
    if has_conflict "$PAPER"; then conflict paper "$PAPER"; fi
    die "Applying patches failed without a conflict to resolve, see the output above.
Fix the patch files, then run: scripts/update-canvas.sh --continue"
  fi
  compile
}

conflict() {
  echo "conflict-$1" > "$STATE/step"
  die "A patch conflicts with the new version of Canvas:
  $(cat "$(git -C "$2" rev-parse --absolute-git-dir)/rebase-apply/msg-clean" 2>/dev/null | head -1)

  cd $2
  git status                 shows the conflicting files, fix those
  git add -A && git am --continue
                             (or 'git am --skip' if Canvas has the same change now)
  repeat this until all patches are applied, then go back and run:
  scripts/update-canvas.sh --continue"
}

compile() {
  say "Rebuilding patches"
  rebuild rebuildAllServerPatches
  echo compile > "$STATE/step"
  say "Compiling"
  gradle :canvas-server:compileJava || die "Lands doesn't compile with the new version of Canvas.
Fix it in $MINECRAFT or $PAPER and commit it there,
or in canvas-server/src/main/java. Then run: scripts/update-canvas.sh --continue"
  finish
}

finish() {
  git add -A -- canvas-server canvas-api build.gradle.kts
  git commit -q -m "Update Canvas" -m "$(cat "$STATE/log")"
  rm -rf "$STATE"
  say "Updated to Canvas $(git log -1 --format='%h (%s)' HEAD^2)"
  echo "Test it before using it:"
  echo "  ./gradlew :canvas-server:test"
  echo "  ./gradlew createLandsJar"
}

start() {
  local ref="${1:-upstream/main}" repo
  [ ! -d "$STATE" ] || die "An update is in progress already, use --continue or --abort"
  [ -z "$(git status --porcelain)" ] || die "There are uncommitted changes, commit those first:
$(git status --short)"

  git remote get-url upstream >/dev/null 2>&1 || git remote add upstream "$UPSTREAM_URL"
  say "Fetching Canvas"
  git fetch --quiet upstream
  git rev-parse --quiet --verify "$ref^{commit}" >/dev/null || die "Unknown ref: $ref"
  if git merge-base --is-ancestor "$ref" HEAD; then
    say "Already up to date with $ref"
    return
  fi

  # applying patches overwrites these, so make sure that nothing is lost
  for repo in "$MINECRAFT" "$PAPER"; do
    if is_repo "$repo"; then
      if has_conflict "$repo"; then die "There's an unfinished 'git am' in $repo"; fi
      [ -z "$(git -C "$repo" status --porcelain)" ] || die "There are uncommitted changes in $repo"
    fi
  done
  if is_repo "$MINECRAFT" && is_repo "$PAPER"; then
    say "Checking for changes which aren't in patches yet"
    rebuild --quiet rebuildAllServerPatches
    [ -z "$(git status --porcelain)" ] || die "Some commits were not in the patches yet. Those were rebuilt, commit them first:
$(git status --short)"
  fi

  mkdir "$STATE"
  git rev-parse HEAD > "$STATE/head"
  git log --reverse --format='%h %s' "HEAD..$ref" > "$STATE/log"
  say "New commits:"
  cat "$STATE/log"
  echo merge > "$STATE/step"
  git merge --quiet --no-ff --no-commit "$ref" || die "Resolve the conflicts above and use 'git add' for each of the files.
Then run: scripts/update-canvas.sh --continue"
  apply_patches
}

continue_update() {
  [ -d "$STATE" ] || die "There's no update in progress"
  local step
  step="$(cat "$STATE/step")"
  case "$step" in
    merge)
      [ -z "$(git diff --name-only --diff-filter=U)" ] || die "There are unresolved conflicts:
$(git diff --name-only --diff-filter=U)"
      apply_patches ;;
    apply)
      apply_patches ;;
    conflict-minecraft|conflict-paper)
      local repo="$MINECRAFT" task=rebuildMinecraftFeaturePatches
      if [ "$step" = conflict-paper ]; then repo="$PAPER" task=rebuildPaperServerFeaturePatches; fi
      if has_conflict "$repo"; then die "Not all patches are applied yet, use 'git am --continue' in $repo"; fi
      [ -z "$(git -C "$repo" status --porcelain)" ] || die "There are uncommitted changes in $repo"
      say "Saving the resolved patches"
      # only this one, the other repository may not have all patches applied yet
      rebuild ":canvas-server:$task"
      apply_patches ;;
    compile)
      for repo in "$MINECRAFT" "$PAPER"; do
        [ -z "$(git -C "$repo" status --porcelain)" ] || die "There are uncommitted changes in $repo"
      done
      compile ;;
    *) die "Unknown step: $step" ;;
  esac
}

abort_update() {
  [ -d "$STATE" ] || die "There's no update in progress"
  local repo
  for repo in "$MINECRAFT" "$PAPER"; do
    if has_conflict "$repo"; then git -C "$repo" am --abort || true; fi
  done
  git reset --quiet --hard "$(cat "$STATE/head")"
  git clean -fdq -- "${FEATURE_DIRS[@]}"
  rm -rf "$STATE"
  say "Applying the previous patches again"
  gradle applyAllPatches
}

case "${1:-}" in
  --continue) continue_update ;;
  --abort) abort_update ;;
  -h|--help) sed -n '2,6p' "$0" | cut -c3- ;;
  *) start "$@" ;;
esac
