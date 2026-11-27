"""Build XerrDialogue against locally installed dependencies (Python 3.10+, JDK 25)."""
import argparse
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

ENTRY_ID = "tuziz_xerr_spoken"
VERSION = "0.1.0"
ENGINE = "0.9.0-beta-177"
ENTRY_CLASS = "dev.tuziz.xerrdialogue.XerrDialogueEntry"


def build(server: Path, target: Path) -> None:
    source = Path(__file__).resolve().parent
    plugins = server / "plugins"
    basic = plugins / "Typewriter/extensions/BasicExtension.jar"
    with ZipFile(basic) as archive:
        base = json.loads(archive.read("extension.json"))

    if base["extension"].get("engineVersion") != ENGINE:
        raise ValueError(f"{basic}: expected Typewriter engine {ENGINE}")
    extension = {
        "name": "XerrDialogue",
        "namespace": "tuziz",
        "version": VERSION,
        "shortDescription": "Dialogue panels for Typewriter and Xerr",
        "description": "Show Typewriter spoken dialogue in a configurable Xerr HUD layout.",
        "engineVersion": ENGINE,
        "pluginVersion": "2.2.0",
        "channel": "NONE",
        "paper": {},
        "dependencies": [{"namespace": "typewritermc", "name": "Basic"}],
    }

    def editor_shape(node):
        # Keep the installed editor schema. Help text belongs to the upstream entry.
        if isinstance(node, list):
            return [editor_shape(item) for item in node
                    if not isinstance(item, dict) or item.get("name") != "help"]
        if isinstance(node, dict):
            return {key: editor_shape(value) for key, value in node.items()}
        return node

    basic_spoken = next(entry for entry in base["entries"] if entry["id"] == "spoken")
    shape = editor_shape(basic_spoken["dataBlueprint"])
    for field in ("layout", "hint", "step", "controls", "reveal"):
        shape["fields"][field] = {"kind": "primitive", "type": "string",
                                  "default": "xerrdialogue_spoken" if field == "layout" else ""}
    shape["fields"]["leftClick"] = {"kind": "primitive", "type": "boolean", "default": True}
    entry = {"id": ENTRY_ID, "name": ENTRY_ID, "extension": extension["name"],
             "className": ENTRY_CLASS, "description": "Show dialogue in an Xerr HUD panel.",
             "color": "#529BB5", "icon": "mingcute:message-4-fill",
             "tags": ["dialogue", "triggerable", "trigger", "entry"],
             "dataBlueprint": shape, "contextKeys": [], "modifiers": []}
    metadata = {key: [] for key in base if key not in {"extension", "entries"}}
    metadata.update(extension=extension, entries=[entry])

    libraries = server / "libraries"
    dependencies = [
        plugins / f"Typewriter-{extension['engineVersion']}.jar",
        basic,
        plugins / "Xerr-2.3.0.jar",
        libraries / "org/purpurmc/purpur/purpur-api/26.3.build.2655-stable/purpur-api-26.3.build.2655-stable.jar",
        libraries / "com/google/code/gson/gson/2.14.0/gson-2.14.0.jar",
        libraries / "org/jetbrains/kotlin/kotlin-stdlib/2.4.20/kotlin-stdlib-2.4.20.jar",
        libraries / "com/github/shynixn/mccoroutine/mccoroutine-bukkit-api/2.22.0/mccoroutine-bukkit-api-2.22.0.jar",
        libraries / "net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar",
    ]
    for module in ("adventure-api", "adventure-key", "adventure-text-minimessage",
                   "adventure-text-serializer-plain", "adventure-text-serializer-legacy"):
        dependencies.append(libraries / f"net/kyori/{module}/5.2.0/{module}-5.2.0.jar")
    dependencies.append(libraries / "net/kyori/examination-api/1.3.0/examination-api-1.3.0.jar")
    chat_modules = sorted((server / "cache/taboolib/com.hiusers.xerr").glob("minecraft-chat-*.jar"))
    if len(chat_modules) != 1:
        raise RuntimeError(f"Expected one installed Xerr chat module, found {chat_modules}")
    dependencies.extend(chat_modules)
    for dependency in dependencies:
        if not dependency.is_file():
            raise FileNotFoundError(dependency)

    target.parent.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory() as staging:
        classes = Path(staging)
        subprocess.run(["javac", "--release", "25", "-encoding", "UTF-8", "-proc:none", "-cp",
                        os.pathsep.join(map(str, dependencies)), "-d", staging,
                        *map(str, sorted(source.joinpath("src/main/java").rglob("*.java")))], check=True)
        with ZipFile(target, "w", ZIP_DEFLATED) as jar:
            jar.writestr("extension.json", json.dumps(metadata, ensure_ascii=False))
            jar.write(source / "LICENSE", "META-INF/LICENSE")
            resources = source / "src/main/resources"
            for path in sorted(resources.rglob("*")):
                if path.is_file():
                    jar.write(path, path.relative_to(resources).as_posix())
            for path in sorted(classes.rglob("*.class")):
                jar.write(path, path.relative_to(classes).as_posix())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server", type=Path, required=True, help="Local Purpur server root with the listed runtime dependencies")
    parser.add_argument("--output", type=Path, default=Path("build") / f"XerrDialogue-{VERSION}.jar")
    args = parser.parse_args()
    build(args.server.resolve(), args.output.resolve())
