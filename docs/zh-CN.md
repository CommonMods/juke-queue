[English](../README.md) · 简体中文

# Juke Queue

在声音设置中选择 ♪，播放游戏音乐或 music 文件夹中的 WAV、AIFF 和 AU 音频。

![Juke Queue](./preview.png)

## 使用方法

桌面版还可以打开本地 M3U 和 M3U8 播放列表。

## 构建与测试

开发中，暂未发布安装包。 在客户端安装。使用 Fabric 时，还需安装与游戏版本匹配的 Fabric API。

Minecraft Java Edition 1.20.1 · Fabric

[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Gradle](testing.md)

```sh
./gradlew check
./gradlew -p loaders/fabric -Pmc=1.20.1 build
```

[报告问题](https://github.com/CommonMods/juke-queue/issues) · [MIT](../LICENSE) · [CommonMods](https://github.com/CommonMods)
