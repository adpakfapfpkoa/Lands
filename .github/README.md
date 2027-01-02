<div align="center">

<a href="https://github.com/adpakfapfpkoa/Lands"><img src="assets/banner.png" alt="Lands" width="100%"></a>

**A performance-focused, region-threaded Minecraft server, forked from [CanvasMC](https://github.com/CraftCanvasMC/Canvas).**

[![Latest release](https://img.shields.io/github/v/release/adpakfapfpkoa/Lands?style=flat-square&label=release)](https://github.com/adpakfapfpkoa/Lands/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/adpakfapfpkoa/Lands/build.yml?branch=lands&style=flat-square&label=build)](https://github.com/adpakfapfpkoa/Lands/actions/workflows/build.yml)
[![Minecraft](https://img.shields.io/badge/minecraft-26.4.1-2ea44f?style=flat-square)](https://www.minecraft.net)
[![Java](https://img.shields.io/badge/java-25%2B-orange?style=flat-square)](https://adoptium.net)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)](../LICENSE)

[Overview](#overview) · [Performance](#performance) · [Features](#features) · [Installation](#installation) · [Configuration](#configuration) · [Development](#development) · [Changelog](../CHANGELOG.md)

</div>

---

## Overview

Lands is a server for large Minecraft communities. It builds on [Folia](https://github.com/PaperMC/Folia), which splits
the world into regions and ticks them in parallel, and on Canvas, which extends and stabilizes Folia. Lands adds
optimizations on top: less work per tick, less memory per chunk and fewer packets per player.

> [!IMPORTANT]
> Lands only runs plugins which support Folia. Plugins written only for Paper or Spigot won't load.

> [!WARNING]
> Lands is young and has not been proven on large public servers. Keep backups, and test it with your plugins first.

## Performance

**Heavy mob load**: 24 players, about 15,200 mobs and villagers, 24 regions.

| Metric | Canvas | Lands | Change |
|---|---:|---:|---:|
| TPS (20 is full speed) | 15.8 | **19.9** | +26% |
| Average tick time | 10.5 ms | **6.3 ms** | −41% |
| CPU cores used | 4.9 | **3.3** | −33% |
| Memory in use | 2,000 MB | **1,280 MB** | −36% |

**Ordinary survival**: 24 players, about 4,100 entities, natural spawning. Both held 20 TPS.

| Metric | Canvas | Lands | Change |
|---|---:|---:|---:|
| Average tick time | 1.41 ms | **1.37 ms** | −3% |
| Memory in use | 1,390 MB | **1,100 MB** | −21% |

Chunk generation is about equal, at around 245 chunks per second for both.

<details>
<summary>Methodology and limitations</summary>
<br>

- Measured in January 2027: Canvas build #1082 against Lands commit `1bc9d34`. Later changes are not included.
- Hardware: Intel i5-13420H (8 cores, 12 threads), GraalVM 25, 6 GB heap.
- Identical settings: 4 region threads with the affinity scheduler, view and simulation distance 8, no gameplay plugins.
- Players were bots standing still on the same machine. Movement, combat, redstone and rails were not tested.
- Each figure is the average of two runs, except Canvas chunk generation, which had one.
- Lands did not yet contain the four newest commits of that Canvas build, so not all of the difference is necessarily
  due to Lands.

Your results will differ.

</details>

## Features

Everything from Canvas is included, with its fixes for region threading and its options. Lands adds the following.

| Area | What Lands does |
|---|---|
| Scheduling | Idle threads pick up waiting regions, and half of the CPU cores tick regions by default |
| Memory | Compact chunk sections and palettes, and less is allocated before it is needed |
| Villagers | Work which cannot succeed is skipped, about 20% faster ticks with 150 villagers in a room |
| Mobs | Less overhead for pathfinding, collisions, spawning, raids and goals |
| Rails | Lines of powered rails switch at once, 5 to 7 times faster |
| Networking | Packets are written with fewer copies, and moving crowds cause fewer locator bar updates |
| Despawning | Mobs which picked up items can despawn again, and spawner mobs can be kept |
| Crowded spots | Optional merging of dropped items and experience orbs |
| Fixes | Shapeless recipes with exact ingredients are matched correctly |

The [changelog](../CHANGELOG.md) lists every change.

### Vanilla behaviour

Optimizations are meant to leave gameplay unchanged. Rails were compared with vanilla on thousands of random layouts,
and villager changes were checked against the original logic millions of times, without finding a difference.

Lands' own changes to behaviour are:

| Difference | Default | How to restore vanilla behaviour |
|---|:---:|---|
| Mobs which picked up items can despawn, unless they have a name, and drop those items | On | `despawn.mobs-with-picked-up-items: false` |
| Locator bar updates may arrive up to one tick later | On | Not configurable |
| Items and experience orbs merge further in crowded spots | Off | Leave the `merging` options off |
| Spawner mobs are kept | Off | Leave `despawn.keep-spawner-mobs` off |
| Random ticks are spread more evenly, with the same average | Off | Leave `random-ticking.rewritten` off |
| The server doesn't stop sneaking players at ledges itself | Off | Leave `player-movement.skip-edge-checks` off |
| Brains of distant mobs tick less often, so they react later and memories last longer | Off | Leave `dynamic-brain-activation.enabled` off |

## Installation

### Requirements

- [Java 25](https://adoptium.net) or newer
- Git, only to build from source

### Download

Get the jar from the [latest release](https://github.com/adpakfapfpkoa/Lands/releases/latest) and start it:

```bash
java -Xms8G -Xmx8G -XX:+UseCompactObjectHeaders --add-modules=jdk.incubator.vector -jar lands-26.4.1.jar --nogui
```

Adjust the memory to your server.

### Build from source

The `lands` branch can be newer than the latest release.

```bash
git clone https://github.com/adpakfapfpkoa/Lands.git
cd Lands
./gradlew applyAllPatches
./gradlew createLandsJar
```

The jar is written to `build/libs/`.

<details>
<summary>Applying patches fails</summary>
<br>

Patches are applied as Git commits, so Git needs a name and email:

```bash
git config --global user.name "Your Name"
git config --global user.email "you@example.com"
```

</details>

## Configuration

| File | Contents |
|---|---|
| `config/lands.yml` | Options added by Lands |
| `config/canvas-server.yml` | Server-wide options of Canvas |
| `config/canvas-worlds.yml` | Per-world defaults of Canvas |
| `config/paper-global.yml` | Region threads and other options of Paper and Folia |

### lands.yml

The file is created on the first start, and new options are added to it after updates.

| Option | Default | Description |
|---|:---:|---|
| `rail-optimization` | `true` | Updates lines of powered and activator rails at once |
| `despawn.mobs-with-picked-up-items` | `true` | Mobs which picked up an item can still despawn, unless they have a name |
| `despawn.drop-picked-up-items` | `true` | Those mobs drop the item when they despawn, except with Curse of Vanishing |
| `despawn.keep-spawner-mobs` | `false` | Mobs from spawners don't despawn |
| `despawn.keep-spawner-mobs-only-in.structures` | `[]` | Limits that to these structures, such as `minecraft:stronghold` |
| `despawn.keep-spawner-mobs-only-in.namespaces` | `[]` | Limits that to all structures of these namespaces, such as of a datapack |
| `merging.crowded-items` | `false` | Dropped items merge over a larger distance where many are piled up |
| `merging.crowded-xp-orbs` | `false` | Experience orbs of any value combine into one where many are piled up |
| `merging.crowded-radius` | `2.0` | How far to look for a crowd and to merge in it, in blocks |
| `merging.crowded-count` | `16` | How many items or orbs make a crowd |
| `dynamic-brain-activation.enabled` | `false` | Brains of mobs far from players are ticked less often |
| `dynamic-brain-activation.start-distance` | `12.0` | Brains within this many blocks of a player are ticked every tick |
| `dynamic-brain-activation.max-tick-interval` | `20` | The most ticks between two brain ticks |
| `dynamic-brain-activation.distance-modifier` | `8` | Interval is the squared distance divided by 2 to this power |
| `dynamic-brain-activation.excluded` | villager, axolotl, hoglin, zombified_piglin, goat | Mobs which are always ticked |
| `player-movement.skip-edge-checks` | `false` | The server leaves stopping sneaking players at ledges to their client |
| `random-ticking.rewritten` | `false` | Picks randomly ticked blocks by weighted sampling, as often as before on average |
| `entity-activation.shared-chunk-scan` | `false` | Looks at each chunk once when activating entities, useful where players are close together |
| `block-entities.efficient-ticker-map` | `true` | Stores block entity tickers in a fastutil map |
| `tracking.update-intervals` | `{}` | Ticks between movement updates by entity type, such as `player: 1`. Others keep the vanilla value |

> [!NOTE]
> Kept spawner mobs don't count toward the mob cap by default, so they can pile up.

### Commands

`/lands help` lists all commands. `/canvas` works as well.

## Development

To update to the latest Canvas:

```bash
scripts/update-canvas.sh
```

The script merges, applies all patches, compiles and commits, and explains what to do if something conflicts. See
[LANDS.md](../LANDS.md) for the project layout and how to make a release.

## Credits

Lands stands on the work of others:

- [CanvasMC](https://github.com/CraftCanvasMC/Canvas), which Lands is a fork of
- [Folia and Paper](https://github.com/PaperMC), the foundation of it all
- [RailOptimization](https://github.com/EasterGhost/RailOptimization) by EasterGhost, originally by FxMorin
- [Lithium](https://github.com/CaffeineMC/lithium) by CaffeineMC
- [DespawnTweaks](https://github.com/txnimc/DespawnTweaks) by txnimc
- Leaf and the other projects Canvas includes, see [its README](../README.md)

Please don't ask those projects for help with Lands.

## License

[GPL-3.0](../LICENSE)
