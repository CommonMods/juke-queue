[English](../README.md) · Русский

# Juke Queue

В настройках музыки и звуков нажмите ♪, чтобы воспроизвести музыку игры или файлы WAV, AIFF и AU из папки music.

![Juke Queue](./preview.png)

## Как пользоваться

Настольная версия также открывает локальные плейлисты M3U и M3U8.

## Сборка и проверка

В разработке. Файлов для установки пока нет. Установите мод на клиент. Для Fabric также понадобится Fabric API для вашей версии игры.

Minecraft Java Edition 1.20.1 · Fabric

[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Gradle](testing.md)

```sh
./gradlew check
./gradlew -p loaders/fabric -Pmc=1.20.1 build
```

[Сообщить об ошибке](https://github.com/CommonMods/juke-queue/issues) · [MIT](../LICENSE) · [CommonMods](https://github.com/CommonMods)
