# Developing Lands

Lands is a fork of [Canvas](https://github.com/CraftCanvasMC/Canvas) with additional optimizations. This file is for
working on it. What it does and how to run it is described in [the README](.github/README.md).

## Building and testing

You need Java 25 or newer, and Git with a name and email configured.

```bash
./gradlew applyAllPatches           # creates the sources from the patches
./gradlew :canvas-server:test       # runs the tests
./gradlew createLandsJar            # writes the jar to build/libs/
```

## Layout

| Where | What's there |
|---|---|
| `canvas-server/src/main/java/io/lands` | Code of Lands. Canvas never changes files there |
| `io.lands.LandsConfiguration` | Options of `config/lands.yml` |
| `io.lands.activation` | Shared entity activation |
| `io.lands.dab` | Dynamic activation of brain |
| `io.lands.despawn` | Despawn rules |
| `io.lands.lithium` | Code taken from Lithium |
| `io.lands.merge` | Merging of items and experience orbs in crowded spots |
| `io.lands.rail` | Rail updates |
| `io.lands.randomtick` | Rewritten random ticking |
| `io.lands.tracking` | Update intervals of entities |
| `canvas-server/src/test/java/io/lands` | Tests of Lands |
| `canvas-server/minecraft-patches/features`, `paper-patches/features` | Patches of Canvas and Lands |
| `lands.gradle.kts` | Build changes: the branding and the `createLandsJar` task |
| `scripts/update-canvas.sh` | Updates to a newer Canvas |
| `.github/workflows/build.yml` | Builds, tests and releases on GitHub |

The root `README.md` is the one of Canvas, and stays unchanged. GitHub shows `.github/README.md` instead.

## Keeping updates easy

- Put new code in `io.lands`, and only call it from patches.
- Changes to Minecraft or Paper are feature patches with a commit message starting with `Lands - `. The update script
  uses this to apply them after the patches of Canvas.
  Commit in `canvas-server/src/minecraft/java` or `paper-server`, then run `./gradlew rebuildAllServerPatches`.
- Build changes belong in `lands.gradle.kts`, options in `io.lands.LandsConfiguration`.
- A new option also belongs in the table of the README.

## Updating Canvas

```bash
scripts/update-canvas.sh
```

This merges the latest `main` branch of Canvas, applies and rebuilds all patches, compiles, and creates a commit. If
something conflicts, it stops and explains what to do. Continue with `--continue`, or go back with `--abort`.
Another branch or commit can be used as well, for example `scripts/update-canvas.sh upstream/ver/26.3`.

Test the result before using it:

```bash
./gradlew :canvas-server:test
./gradlew createLandsJar
```

## Releasing

1. Add a section for the new version to [CHANGELOG.md](CHANGELOG.md), headed `## <tag> - <date>`. It becomes the text
   of the release, and the release fails without it.
2. Push the commit, then a new tag starting with `v`. GitHub tests and builds the jar, and publishes it.

Later releases for the same Minecraft version get a number added:

```bash
git tag v26.4.1-3
git push origin v26.4.1-3
```

## Credits

- Despawning of mobs which picked up items, and keeping spawner mobs (`io.lands.despawn`):
  [DespawnTweaks](https://github.com/txnimc/DespawnTweaks) by txnimc, LGPL-3.0, rewritten as server patches
- Rail updates (`io.lands.rail`): [RailOptimization](https://github.com/EasterGhost/RailOptimization) by EasterGhost,
  originally by FxMorin, GPL-3.0
- Sleeping sculk blocks, game event registries, raids, useless sensors and behaviors, long jumps, and several smaller
  optimizations (`io.lands.lithium` and patches): [Lithium](https://github.com/CaffeineMC/lithium) by CaffeineMC,
  LGPL-3.0. Only parts which Canvas and Paper don't have already, and which work with region threading, are included.
- Primitive collections, axis lookups, the order of iterating outwards, and chunk packet allocations:
  [Leaf](https://github.com/Winds-Studio/Leaf) by Winds Studio, which took them from Gale, Lithium (LGPL-3.0) and
  Pluto (GPL-3.0). The headers of Leaf's patches name the original authors
- Dynamic activation of brain (`io.lands.dab`): [Pufferfish](https://github.com/pufferfish-gg/Pufferfish), GPL-3.0, by
  way of Leaf
