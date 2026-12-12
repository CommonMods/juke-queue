<img src="common/src/main/resources/assets/juke_queue/icon.png" width="72" align="right" alt="">

# Juke Queue

Play Minecraft music on demand or queue local music while you play. This early client prototype targets **Fabric 1.20.1**.

[日本語](docs/ja.md) · [Português do Brasil](docs/pt-BR.md) · [Deutsch](docs/de.md) · [Español](docs/es.md) · [Français](docs/fr.md) · [简体中文](docs/zh-CN.md) · [한국어](docs/ko.md) · [Русский](docs/ru.md) · [Tiếng Việt](docs/vi.md)

![Choosing music and skipping tracks in Minecraft](docs/demo.gif)

[View a still screenshot](docs/preview.png)

## In Minecraft

Open **Options → Music & Sounds → ♪**. Choose **Minecraft music** to browse the game's tracks or **Music folder** to play audio from the instance's `music` directory. Add local WAV, AIFF or AU files with supported PCM encoding. The mod uses the music already installed with the game.

## Try the desktop player

Run `./gradlew runPlayer` with JDK 17 available. Choose audio files or a local UTF-8 M3U or M3U8 playlist. Use **Pause**, **Resume**, **Next** and **Stop** to control playback. The desktop player tests the local queue without launching Minecraft. Streaming URLs and network playlists are outside this preview.

## Installation and development status

The in-game build currently targets Minecraft Java Edition 1.20.1 on Fabric.

These are development builds. No public release is available yet. A green build confirms compilation and packaging. Check [the test notes](docs/testing.md) before trying a development JAR.

Use an isolated game instance with the matching loader. Place the matching JAR in its `mods` folder. Fabric also requires [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) for the same game version. This client mod does not require a server installation.

Run `./gradlew check` for unit tests. To build the 1.20.1 Fabric client, run `./gradlew -p loaders/fabric -Pmc=1.20.1 build` with Gradle running on JDK 25 and a JDK 17 toolchain available. On Windows use `gradlew.bat` in place of `./gradlew`. The JAR appears in `loaders/fabric/build/libs`.

## Feedback and license

[Report a problem](https://github.com/CommonMods/juke-queue/issues) with the game version and steps to reproduce it. [Contributions](https://github.com/CommonMods/.github/blob/main/CONTRIBUTING.md) are welcome.

[MIT](LICENSE) · [CommonMods](https://github.com/CommonMods) · Modpacks may include this mod with its license notice.

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
