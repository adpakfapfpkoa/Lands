# Lands

A fork of [CanvasMC](https://github.com/CraftCanvasMC/Canvas) (Folia) for Minecraft 26.4.1, focused on low MSPT and
memory usage with many players, while keeping vanilla behavior.

Like Folia, it only runs plugins which support region threading. Java 25 is required.

## Building

```bash
git config --global user.name "Your Name"          # patches are applied as commits
git config --global user.email "you@example.com"
./gradlew applyAllPatches
./gradlew createLandsJar                           # build/libs/lands-26.4.1.jar
```

## More

- [Updating from Canvas and development](../LANDS.md)
- Options added by Lands are in `config/lands.yml`, those of Canvas in `config/canvas-server.yml` and
  `config/canvas-worlds.yml`
- Packages, folders and the names of those files are the ones of Canvas, for compatibility with plugins and updates

Please don't ask for support for Lands at CanvasMC, Folia or Paper.

## License

[GPL-3.0](../LICENSE), like Canvas. Contains work of CanvasMC, Folia, Paper and other projects, see
[the README of Canvas](../README.md) and the credits in [LANDS.md](../LANDS.md).
