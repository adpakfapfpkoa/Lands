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
./gradlew createLandsJar
```

## Releasing

Push a tag starting with `v`. GitHub then tests and builds the jar, and publishes it as a release.

```bash
git tag v26.4.1
git push origin v26.4.1
```

## Keeping updates easy

- Put new code in `canvas-server/src/main/java/io/lands`, and only call it from patches. Canvas never changes files there.
- Changes to Minecraft or Paper are feature patches with a commit message starting with `Lands - `. The update script
  uses this to apply them after the patches of Canvas.
  Commit in `canvas-server/src/minecraft/java` or `paper-server`, then run `./gradlew rebuildAllServerPatches`.
- Build changes belong in `lands.gradle.kts`, options in `io.lands.LandsConfiguration` (`config/lands.yml`).

## Credits

- Despawning of mobs which picked up items, and keeping spawner mobs (`io.lands.despawn`):
  [DespawnTweaks](https://github.com/txnimc/DespawnTweaks) by txnimc, LGPL-3.0, rewritten as server patches
- Rail updates (`io.lands.rail`): [RailOptimization](https://github.com/EasterGhost/RailOptimization) by EasterGhost,
  originally by FxMorin, GPL-3.0
- Sleeping sculk blocks, game event registries, raids, useless sensors and behaviors, long jumps, and several smaller
  optimizations (`io.lands.lithium` and patches): [Lithium](https://github.com/CaffeineMC/lithium) by CaffeineMC,
  LGPL-3.0. Only parts which Canvas and Paper don't have already, and which work with region threading, are included.
