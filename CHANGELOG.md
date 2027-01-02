# Changelog

All notable changes of Lands. Releases are named after the Minecraft version, with a number added for later releases of
the same version. Performance figures come from benchmarks with bots and synthetic worlds, so results on your server
will differ.

## v26.4.1-4 - 2027-01-02

Adds optional performance settings, ported from or inspired by [Leaf](https://github.com/Winds-Studio/Leaf), and a few
small optimizations.

### Before you upgrade

- You don't need to change anything. The new options which change behaviour are off by default.
- The new options are added to your existing `config/lands.yml` on the first start. Changes apply after a restart.
- The new options are covered by automated tests, but weren't tried on a running server with players. Try them on a test
  server before enabling them.

### Added

- **Shared entity activation** (`entity-activation.shared-chunk-scan` in `config/lands.yml`), off by default. Each
  chunk around players is looked at once, rather than once for each player close to it. The same entities are active.
- **Choice of the block entity ticker map** (`block-entities.efficient-ticker-map`), on by default. The fastutil map
  was already used; turning this off goes back to a `HashMap`.
- **Rewritten random ticking** (`random-ticking.rewritten` in `config/lands.yml`), off by default. Blocks to tick are
  sampled over all tickable blocks of a region, weighted by their number in each section, and a random number is only
  drawn for ticked blocks. Blocks are ticked as often as before on average, but more evenly spread. Rain, snow and
  thunder are unchanged. The gain is likely small, as Canvas already skips most of that work. The idea is from
  [Leaf](https://github.com/Winds-Studio/Leaf).
- **Skipping edge checks of players** (`player-movement.skip-edge-checks` in `config/lands.yml`), off by default. The
  server no longer stops sneaking players at ledges itself, and relies on their client for it. The gain is likely small,
  as the check only does work while a player sneaks. Ported from [Leaf](https://github.com/Winds-Studio/Leaf).
- **Update intervals of entities** (`tracking.update-intervals` in `config/lands.yml`): set by entity type how often
  movement is sent to players. `player: 1` sends players every tick instead of every second tick, which is smoother and
  uses more bandwidth. Higher values, such as for items, save bandwidth. Nothing changes without entries.
- **Dynamic activation of brain** (`dynamic-brain-activation` in `config/lands.yml`), off by default. Brains of mobs far
  from players are ticked less often, by default between every tick within 12 blocks and every 20 ticks far away. Those
  mobs react later. Mobs in water or lava, and the excluded types, are not slowed down. Ported from
  [Leaf](https://github.com/Winds-Studio/Leaf), from Pufferfish.

### Performance

- Where the native compression library isn't available, packets are no longer copied before compressing them. Usual
  Linux servers use the library and aren't affected.
- Fire immunity is only checked for burning entities, unchanged movement isn't compared again, and vehicle collision
  events are only created if a plugin listens.
- Entities which don't move horizontally no longer look up the speed factor of the block they are on, and a factor of 1
  no longer creates a new vector. Ported from [Leaf](https://github.com/Winds-Studio/Leaf), from Gale. The effect on a
  whole server was not measured.

## v26.4.1-3 - 2027-01-02

A small performance release. There are no new options and no intended changes to gameplay, and you don't need to change
anything to upgrade.

### Performance

Small optimizations ported from [Leaf](https://github.com/Winds-Studio/Leaf). Their effect on a whole server was not
measured, so don't expect a visible change in TPS or memory.

- Building chunk packets creates fewer objects.
- The Alternate Current redstone implementation, if you use it, no longer copies a list of settings on each use.
- The order of searching outwards from a position, used for searches around a mob or block, is cached for small areas.
- Bounding box and axis calculations are more direct.
- Connection throttle times, local mob cap counts (only used with per-player mob spawning turned off) and advancement
  triggers are stored in more compact collections.

## v26.4.1-2 - 2027-01-02

### Before you upgrade

- **Mobs which picked up items can now despawn**, unless they have a name. In vanilla they stay forever. Set
  `despawn.mobs-with-picked-up-items: false` in `config/lands.yml` to keep the vanilla behaviour.
- New options are added to your existing `config/lands.yml` on the first start.

### Added

- **Despawn control**, based on [DespawnTweaks](https://github.com/txnimc/DespawnTweaks) by txnimc:
  - Mobs which picked up items can despawn again, and drop those items when they do, except with Curse of Vanishing.
  - Optionally, mobs from spawners don't despawn (`despawn.keep-spawner-mobs`, off by default). This can be limited to
    certain structures or datapack namespaces.
- **Merging in crowded spots**, off by default:
  - `merging.crowded-items`: dropped items merge over a larger distance where many are piled up. Stacks keep their
    normal size, and nothing merges through walls.
  - `merging.crowded-xp-orbs`: experience orbs of any value combine into one where many are piled up.
  - `merging.crowded-radius` and `merging.crowded-count` set the distance and what counts as a crowd.

### Performance

- Path nodes are reused between searches. Each search allocates about half as much and takes the same time. The effect
  on a whole server is small.
- Parsing identifiers in the `minecraft` namespace allocates half as much.
- When the shape of a block changes, only mobs which have a path or are riding are asked to recompute it. In a
  benchmark with redstone machines and 400 mobs this halved the profiled share of that step, but average tick time did
  not measurably change.

### Upstream

- Updated to the latest Paper.
- Updated to newer Canvas, which includes:
  - Faster player list ticking, packet broadcasting and visibility checks
  - An update of the Folia changes, with fixes and cleanups
  - Handling of region tick state when regions merge or split

### Documentation

- Rewritten README and developer notes, and added this changelog. Release notes are now taken from it.

## v26.4.1 - 2027-01-01

The first release of Lands, a fork of [CanvasMC](https://github.com/CraftCanvasMC/Canvas) for Minecraft 26.4.1.

### Scheduling

- Idle threads pick up regions which are waiting, and by default half of the CPU cores tick regions.

### Memory

- Block entity layers and ticking block maps are only created when needed.
- Chunk sections and palettes take less space, and sections with a single value share their data. With 160 players,
  live heap went from 2130 to 1920 MB.
- Small reference lists no longer keep an index map.
- Pathfinding keeps far fewer nodes: 370,000 to 15,000 with 2,400 mobs.
- Advancement tracking takes less memory per player.

### Mobs and villagers

- Fewer allocations in pathfinding, entity collisions and natural spawning.
- Less work per tick for mob counting and goals.
- Villager behaviours which can't start are skipped, and distance and visibility of nearby entities are calculated
  once. With 16 regions of 150 villagers each, average tick time went down by 21% and memory per villager by about
  15 KB.
- Job site competitors are only looked for after something changed, and the search for the nearest point of interest
  only checks sections in range.

### Networking

- Packet headers are written in place, and fewer objects are created for each sent packet. With 160 players in one
  region, total CPU use went down by 16%.
- Locator bar waypoints are updated once per tick, and updates which change nothing are skipped. With 160 players,
  average tick time went from 8.1 to 6.1 ms and outgoing traffic fell by 37%.

### Blocks

- Lines of powered and activator rails update at once, 5 to 7 times faster, with the same result as vanilla. Ported
  from [RailOptimization](https://github.com/EasterGhost/RailOptimization) by EasterGhost, originally by FxMorin.
  Option: `rail-optimization`.

### From Lithium

Parts of [Lithium](https://github.com/CaffeineMC/lithium) which Canvas and Paper don't have already and which work with
region threading:

- Inactive sculk sensors, shriekers and catalysts sleep.
- Game event registries are only created where something listens.
- Raids cache the ominous banner and update the boss bar once per tick.
- Goats, adult mobs, frogs and nitwits skip sensors and behaviours which can't do anything.
- Long jumps are chosen faster, and several smaller allocations and lookups are gone.

### Fixed

- Shapeless recipes with exact ingredients are matched correctly.

### Server and tooling

- Renamed to Lands in the console, commands, metrics and jar. `/canvas` still works, and packages, permissions and
  config files keep their names, so plugins stay compatible.
- `config/lands.yml` with comments is created on the first start.
- `scripts/update-canvas.sh` updates to a newer Canvas.
- GitHub builds and tests every change, and publishes releases for version tags.
