"""Check localizations, source layout and the contents of an installable mod."""
import json
from pathlib import Path
import re
import sys
import zipfile


def require(valid, message):
    if not valid:
        raise SystemExit(message)


def check_docs():
    for language in "en de es fr ja ko pt-BR ru vi zh-CN".split():
        path = Path("README.md" if language == "en" else f"docs/{language}.md")
        require(path.is_file(), f"Missing {path}")
        for link in re.findall(r"\]\(([^)]+)\)", path.read_text(encoding="utf-8")):
            if "://" not in link and not link.startswith("#"):
                require((path.parent / link.split("#")[0]).exists(), f"{path}: broken {link}")


def check_translations(mod):
    directory = Path(f"common/src/main/resources/assets/{mod}/lang")
    expected = None
    for locale in "en_us de_de es_es fr_fr ja_jp ko_kr pt_br ru_ru vi_vn zh_cn".split():
        path = directory / (locale + ".json")
        messages = json.loads(path.read_text(encoding="utf-8"))
        require(messages and all(s.strip() for s in messages.values()), f"Empty text in {path}")
        actual = {k: sorted(re.findall(r"%(?:[0-9]+\$)?[dsf]", v)) for k, v in messages.items()}
        if expected is None:
            expected = actual
        require(actual == expected, f"Check keys and placeholders in {path}")


def check_jar(mod, loader, mc):
    folder = Path("loaders") / loader / "build/libs"
    files = list(folder.glob(f"*-{loader}-mc{mc}-*.jar"))
    require(len(files) == 1, f"Expected one installable jar in {folder}, found {files}")
    metadata = {"forge": "META-INF/mods.toml", "fabric": "fabric.mod.json",
                "neoforge": "META-INF/neoforge.mods.toml"}[loader]
    with zipfile.ZipFile(files[0]) as archive:
        require(archive.testzip() is None, "Damaged jar")
        names = set(archive.namelist())
        require("LICENSE" in names, "Missing license")
        require(not any(x.endswith("ClientSmoke.class") or x.startswith("net/minecraft/") for x in names),
                "Unexpected test or game class")
        text = archive.read(metadata).decode()
        require(mc in text and mod in text and "${" not in text, "Incorrect metadata")
        hooks = json.loads(archive.read(mod + ".mixins.json"))
        for hook in hooks["client"]:
            require((hooks["package"] + "." + hook).replace(".", "/") + ".class" in names,
                    "Missing mixin class " + hook)
        if loader == "forge":
            require(hooks["refmap"] in names, "Missing Forge refmap")


def main():
    check_docs()
    mod = "juke_queue"
    check_translations(mod)
    targets = json.loads(Path("versions/targets.json").read_text())
    if len(sys.argv) > 1:
        check_jar(mod, *sys.argv[1:])
        return
    matrix = []
    for mc, target in targets.items():
        for loader in ("fabric", "forge", "neoforge"):
            if loader in target:
                jdks = list(dict.fromkeys([target["java"], 21 if loader == "forge" else 25]))
                matrix.append({"loader": loader, "mc": mc, "jdk": "\n".join(map(str, jdks))})
    require(matrix, "No target clients configured")
    print("matrix=" + json.dumps(matrix))


if __name__ == "__main__":
    main()
