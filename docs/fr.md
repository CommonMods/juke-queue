[English](../README.md) · Français

# Juke Queue

Sélectionnez ♪ dans les options audio pour écouter la musique du jeu ou des fichiers WAV, AIFF et AU du dossier music.

![Juke Queue](./preview.png)

## Utilisation

L’application de bureau accepte aussi les listes locales M3U et M3U8.

## Compilation et tests

En développement. Aucun fichier n’est encore publié. Installez le mod côté client. Avec Fabric, ajoutez la version de Fabric API qui correspond à votre jeu.

Minecraft Java Edition 1.20.1 · Fabric

[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Gradle](testing.md)

```sh
./gradlew check
./gradlew -p loaders/fabric -Pmc=1.20.1 build
```

[Signaler un problème](https://github.com/CommonMods/juke-queue/issues) · [MIT](../LICENSE) · [CommonMods](https://github.com/CommonMods)
