# Lands

A fork of [Canvas](https://github.com/CraftCanvasMC/Canvas) with additional optimizations.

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
./gradlew createPaperclipJar
```

## Keeping updates easy

- Put new code in `canvas-server/src/main/java/io/lands`, and only call it from patches. Canvas never changes files there.
- Changes to Minecraft or Paper are feature patches with a commit message starting with `Lands - `. The update script
  uses this to apply them after the patches of Canvas.
  Commit in `canvas-server/src/minecraft/java` or `paper-server`, then run `./gradlew rebuildAllServerPatches`.
- Build changes belong in `lands.gradle.kts`, options in `io.lands.LandsConfiguration` (`config/lands.yml`).

## Credits

- Rail updates (`io.lands.rail`): [RailOptimization](https://github.com/EasterGhost/RailOptimization) by EasterGhost,
  originally by FxMorin, GPL-3.0
