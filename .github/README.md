<div align="center">

<a href="https://github.com/adpakfapfpkoa/Lands"><img src="assets/banner.png" alt="Lands" width="100%"></a>

### More players. Less lag. Still vanilla.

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

160 simulated players and about 2,400 mobs, spread over 16 regions:

| | Canvas | Lands | |
|---|:---:|:---:|:---:|
| **TPS** | ~5 | **20** | steady ¹ |
| **Average tick** | 9.2 ms | **6.0 ms** | 🟢 −35% |
| **P95 tick** | 13.8 ms | **8.9 ms** | 🟢 −36% |
| **P99 tick** | 18.6 ms | **13.0 ms** | 🟢 −30% |
| **Memory in use** | 2,630 MB | **1,940 MB** | 🟢 −26% |

<sub>Measured on an i5-13420H (12 threads) with a 3 GB heap and default settings. These are simulated players on one
machine, so your results will differ.<br>
¹ Mostly because Canvas ticks regions with one thread by default, while Lands uses half of the CPU threads. Canvas can be
configured to use more.</sub>

## ✨ Features

| | |
|---|---|
| 🧵 **Smarter scheduling** | Idle threads pick up waiting regions, and the number of threads fits your CPU by default |
| 🧠 **Lighter chunks** | Compact chunk sections and palettes, and nothing is allocated before it's needed |
| 🏘️ **Crowded villages** | Villagers skip work that can't succeed. About **20% faster ticks** with 150 villagers in a room |
| 🚄 **Fast rails** | Lines of powered rails switch at once, **5–7× faster**, with the same result as vanilla |
| 📡 **Leaner networking** | Packets are written with fewer copies, and moving crowds cause fewer locator bar updates |
| 🐄 **Cheaper mobs** | Less overhead for pathfinding, collisions, spawning and mob goals |

Everything from Canvas is included as well, with its fixes for region threading and its many options.

### 🌱 Vanilla first

Optimizations shouldn't change how the game plays. Rails were compared with vanilla on thousands of random layouts, and
villager changes were checked against the original logic millions of times, without finding a difference. The one
intentional change: locator bar updates for players may arrive up to one tick later.

## 🚀 Quick start

You need [Java 25](https://adoptium.net) and Git.

```bash
git clone https://github.com/adpakfapfpkoa/Lands.git
cd Lands
./gradlew applyAllPatches
./gradlew createLandsJar
```

Then start `build/libs/lands-26.4.1.jar`:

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
- Lithium, Leaf and the other projects Canvas includes, see [its README](../README.md)

Please don't ask those projects for help with Lands.

Licensed under [GPL-3.0](../LICENSE).

<div align="center">
<br>

**Build big. Tick fast.** 🌳

</div>
