[English](../README.md) · 日本語

# Juke Queue

サウンド設定の ♪ から、ゲームの曲や music フォルダーの音楽を再生できます。WAV、AIFF、AU に対応しています。

![Juke Queue](./preview.png)

## 使い方

デスクトップ版ではローカルの M3U と M3U8 も開けます。

## ビルドと動作確認

開発版です。公開用ファイルはまだ配布していません。 クライアント側に導入します。Fabric では対象バージョンの Fabric API も必要です。

Minecraft Java Edition 1.20.1 · Fabric

[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Gradle](testing.md)

```sh
./gradlew check
./gradlew -p loaders/fabric -Pmc=1.20.1 build
```

[不具合を報告](https://github.com/CommonMods/juke-queue/issues) · [MIT](../LICENSE) · [CommonMods](https://github.com/CommonMods)
