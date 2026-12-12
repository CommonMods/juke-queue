[English](../README.md) · 한국어

# Juke Queue

음악 및 소리 설정에서 ♪를 눌러 게임 음악이나 music 폴더의 WAV, AIFF, AU 파일을 재생하세요.

![Juke Queue](./preview.png)

## 사용 방법

데스크톱 버전에서는 로컬 M3U 및 M3U8 재생 목록도 열 수 있습니다.

## 빌드 및 테스트

개발 중이며 아직 배포 파일이 없습니다. 클라이언트에 설치하세요. Fabric을 사용한다면 게임 버전에 맞는 Fabric API도 설치하세요.

Minecraft Java Edition 1.20.1 · Fabric

[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Gradle](testing.md)

```sh
./gradlew check
./gradlew -p loaders/fabric -Pmc=1.20.1 build
```

[문제 신고](https://github.com/CommonMods/juke-queue/issues) · [MIT](../LICENSE) · [CommonMods](https://github.com/CommonMods)
