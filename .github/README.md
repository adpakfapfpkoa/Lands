<div align="center">

<a href="https://github.com/adpakfapfpkoa/Lands"><img src="assets/banner.png" alt="Lands" width="100%"></a>

### More players. Less lag.

A fast, memory-efficient [CanvasMC](https://github.com/CraftCanvasMC/Canvas) fork for large Minecraft servers.

[![Minecraft](https://img.shields.io/badge/Minecraft-26.4.1-3fb950?style=for-the-badge)](https://www.minecraft.net)
[![Java](https://img.shields.io/badge/Java-25+-f89820?style=for-the-badge)](https://adoptium.net)
[![Folia](https://img.shields.io/badge/Region_threaded-Folia-8957e5?style=for-the-badge)](https://github.com/PaperMC/Folia)
[![License](https://img.shields.io/badge/License-GPL--3.0-1f6feb?style=for-the-badge)](../LICENSE)

[**Benchmarks**](#-benchmarks) · [**Features**](#-features) · [**Quick start**](#-quick-start) · [**Configuration**](#%EF%B8%8F-configuration) · [**Development**](#-development)

</div>

---

Folia splits your world into regions and ticks them in parallel. Canvas makes that stable. **Lands makes it lean**: less
work per tick, less memory per chunk, and fewer packets per player.

## 📊 Benchmarks

**Heavy mob load**: 24 players, about 15,200 mobs and villagers, 24 regions.

| | Canvas | Lands | |
|---|:---:|:---:|:---:|
| **TPS** (20 is full speed) | 15.8 | **19.9** | 🟢 +26% |
| **Average tick** | 10.5 ms | **6.3 ms** | 🟢 −41% |
| **CPU cores used** | 4.9 | **3.3** | 🟢 −33% |
| **Memory in use** | 2,000 MB | **1,280 MB** | 🟢 −36% |

**Ordinary survival**: 24 players, about 4,100 entities, natural spawning. Both held 20 TPS.

| | Canvas | Lands | |
|---|:---:|:---:|:---:|
| **Average tick** | 1.41 ms | **1.37 ms** | −3% |
| **Memory in use** | 1,390 MB | **1,100 MB** | 🟢 −21% |

**Chunk generation** is about the same: both generate around 245 chunks per second.

<details>
<summary><b>How this was measured</b></summary>
<br>

- January 2027, Canvas build #1082 against Lands `1bc9d34`.
- i5-13420H (8 cores, 12 threads), GraalVM 25, 6 GB heap.
- The same settings for both: 4 region threads with the affinity scheduler, view and simulation distance 8, no gameplay
  plugins.
- Players were bots standing still on the same machine. Movement, combat, redstone and rails were not tested.
- Each figure is the average of two runs, except Canvas chunk generation, which had one.
- Lands didn't have the four newest commits of that Canvas build yet, so not all of the difference is necessarily due to
  Lands.

Your results will differ.

</details>

## ✨ Features

| | |
|---|---|
| 🧵 **Smarter scheduling** | Idle threads pick up waiting regions, and half of your CPU cores tick regions by default |
| 🧠 **Lighter memory** | Compact chunk sections and palettes, and less is allocated before it's needed |
| 🏘️ **Crowded villages** | Villagers skip work that can't succeed. About **20% faster ticks** with 150 villagers in a room |
| 🚄 **Fast rails** | Lines of powered rails switch at once, **5–7× faster**, with the same result as vanilla |
| 📡 **Leaner networking** | Packets are written with fewer copies, and moving crowds cause fewer locator bar updates |
| 🐄 **Cheaper mobs** | Less overhead for pathfinding, collisions, spawning, raids and mob goals |
| 🧹 **Despawn control** | Mobs that picked up items can despawn again, and spawner mobs can be kept |

Everything from Canvas is included as well, with its fixes for region threading and its many options. Lands also fixes
matching of shapeless recipes with exact ingredients.

### 🌱 How vanilla is it?

Optimizations shouldn't change how the game plays. Rails were compared with vanilla on thousands of random layouts, and
villager changes were checked against the original logic millions of times, without finding a difference.

Two things do behave differently:

- **Mobs that picked up items can despawn**, unless they have a name. In vanilla they stay forever. They drop what they
  picked up when they go. Set `despawn.mobs-with-picked-up-items: false` to get vanilla behaviour back.
- **Locator bar updates** for players may arrive up to one tick later.

## 🚀 Quick start

You need [Java 25](https://adoptium.net) or newer.

**Download** the jar from the [latest release](https://github.com/adpakfapfpkoa/Lands/releases/latest). A release can be
behind the code, so build it yourself to get the newest changes. That also needs Git:

```bash
git clone https://github.com/adpakfapfpkoa/Lands.git
cd Lands
./gradlew applyAllPatches
./gradlew createLandsJar
```

The jar is written to `build/libs/`. Start it like this:

```bash
java -Xms8G -Xmx8G -XX:+UseCompactObjectHeaders --add-modules=jdk.incubator.vector -jar lands-26.4.1.jar --nogui
```

<details>
<summary><b>Applying patches fails?</b></summary>
<br>

Patches are applied as Git commits, so Git needs to know a name and email:

```bash
git config --global user.name "Your Name"
git config --global user.email "you@example.com"
```

</details>

> [!IMPORTANT]
> Lands only runs plugins that **support Folia**. Ordinary Paper or Spigot plugins won't load.

> [!WARNING]
> Lands is new and hasn't been proven on large public servers yet. Make backups, and test it with your plugins first.

## ⚙️ Configuration

| File | What's inside |
|---|---|
| `config/lands.yml` | Options added by Lands |
| `config/canvas-server.yml` | Server-wide options from Canvas |
| `config/canvas-worlds.yml` | Defaults for each world from Canvas |
| `config/paper-global.yml` | Region threads and other options from Paper and Folia |

`config/lands.yml` is created on the first start:

| Option | Default | What it does |
|---|:---:|---|
| `rail-optimization` | `true` | Updates lines of powered and activator rails at once |
| `despawn.mobs-with-picked-up-items` | `true` | Mobs that picked up an item can still despawn, unless they have a name |
| `despawn.drop-picked-up-items` | `true` | Those mobs drop the item when they despawn, except with Curse of Vanishing |
| `despawn.keep-spawner-mobs` | `false` | Mobs from spawners don't despawn |
| `despawn.keep-spawner-mobs-only-in.structures` | `[]` | Limit that to these structures, such as `minecraft:stronghold` |
| `despawn.keep-spawner-mobs-only-in.namespaces` | `[]` | Limit that to all structures of these namespaces, such as of a datapack |

| `merging.crowded-items` | `false` | Dropped items merge over a larger distance where many are piled up |
| `merging.crowded-xp-orbs` | `false` | XP orbs of any value combine into one where many are piled up |
| `merging.crowded-radius` | `2.0` | How far to look for a crowd and to merge in it, in blocks |
| `merging.crowded-count` | `16` | How many items or orbs make a crowd |

> [!NOTE]
> Kept spawner mobs don't count toward the mob cap by default, so they can pile up.

Use `/lands help` for all commands. `/canvas` works too.

## 🔧 Development

Updating to the latest Canvas takes one command:

```bash
scripts/update-canvas.sh
```

It merges, applies all patches, compiles and commits, and explains what to do if something conflicts. See
[LANDS.md](../LANDS.md) for how the project is organized.

## 💚 Credits

Lands stands on the work of others:

- [**CanvasMC**](https://github.com/CraftCanvasMC/Canvas), which this is a fork of
- [**Folia** and **Paper**](https://github.com/PaperMC), the foundation of it all
- [**RailOptimization**](https://github.com/EasterGhost/RailOptimization) by EasterGhost, originally by FxMorin
- [**Lithium**](https://github.com/CaffeineMC/lithium) by CaffeineMC
- [**DespawnTweaks**](https://github.com/txnimc/DespawnTweaks) by txnimc
- Leaf and the other projects Canvas includes, see [its README](../README.md)

Please don't ask those projects for help with Lands.

Licensed under [GPL-3.0](../LICENSE).

<div align="center">
<br>

**Build big. Tick fast.** 🌳

</div>
