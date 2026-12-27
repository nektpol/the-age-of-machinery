"""Read-only static Create+ authoring catalog; never launches Minecraft or alters a profile."""
from __future__ import annotations

import argparse
import json
import math
import re
from pathlib import Path
from zipfile import ZIP_DEFLATED, BadZipFile, ZipFile, ZipInfo

RECIPE = re.compile(r"data/([a-z0-9_.-]+)/recipes?/([a-z0-9_./-]+)\.json$")
LANG = re.compile(r"assets/([a-z0-9_.-]+)/lang/en_us\.json$")
MAX_JSON_BYTES = 4 * 1024 * 1024


def finite_float(value):
    number = float(value)
    if not math.isfinite(number):
        raise ValueError("Non-finite number")
    return number


def collect(profile):
    profile = Path(profile).resolve()
    mods = profile / "mods"
    if not mods.is_dir():
        raise ValueError("Profile must contain a mods directory.")
    jars = sorted(mods.glob("*.jar"))
    if not jars:
        raise ValueError("No mod JARs found in the profile's mods directory.")

    recipes, names, errors = [], [], []

    def inspect(source, entry, read, size):
        recipe, lang = RECIPE.fullmatch(entry), LANG.fullmatch(entry)
        if not recipe and not lang:
            return
        if size > MAX_JSON_BYTES:
            errors.append({"source": source, "entry": entry, "reason": "JSON exceeds size limit"})
            return
        try:
            document = json.loads(read().decode("utf-8-sig"), parse_float=finite_float, parse_constant=finite_float)
            if not isinstance(document, dict):
                raise ValueError("Expected object")
        except (ValueError, UnicodeError, OSError, RuntimeError, BadZipFile, NotImplementedError) as error:
            errors.append({"source": source, "entry": entry, "reason": type(error).__name__})
            return
        if recipe:
            recipes.append({"id": f"{recipe[1]}:{recipe[2]}", "source": source, "entry": entry,
                            "serializer": document.get("type"), "definition": document})
        else:
            for key, value in sorted(document.items()):
                if key.startswith(("item.", "block.")) and isinstance(value, str):
                    names.append({"key": key, "label": value, "source": source})

    for jar in jars:
        source = f"mods/{jar.name}"
        try:
            with ZipFile(jar) as archive:
                for entry in sorted(archive.infolist(), key=lambda info: info.filename):
                    if not entry.is_dir():
                        inspect(source, entry.filename, lambda: archive.read(entry), entry.file_size)
        except (OSError, BadZipFile) as error:
            errors.append({"source": source, "reason": type(error).__name__})

    # KubeJS data can contain static additions or overrides. Preserve every candidate
    # separately; never guess runtime precedence or execute any scripts.
    data = profile / "kubejs" / "data"
    if data.is_dir():
        for file in sorted(data.rglob("*.json")):
            if file.is_file():
                entry = "data/" + file.relative_to(data).as_posix()
                try:
                    inspect("kubejs", entry, file.read_bytes, file.stat().st_size)
                except OSError as error:
                    errors.append({"source": "kubejs", "entry": entry, "reason": type(error).__name__})

    script_names = []
    for directory in ("server_scripts", "startup_scripts"):
        folder = profile / "kubejs" / directory
        if folder.is_dir():
            script_names.extend(file.relative_to(profile).as_posix() for file in sorted(folder.rglob("*.js")) if file.is_file())

    return {
        "formatVersion": 1,
        "scope": "Static candidates from top-level profile mod JARs and kubejs/data; not the active Minecraft registries.",
        "limitations": [
            "Recipe duplicates are preserved; active overrides and conditions are not resolved.",
            "Language keys are display-name candidates, not proof of registered item IDs.",
            "Nested mod JARs, externally loaded pack recipes, generated recipes and script effects are not scanned.",
            "KubeJS script filenames are reported without script contents; world data, logs and other configs are not read."
        ],
        "mods": [jar.name for jar in jars],
        "recipeResources": recipes,
        "itemAndBlockLanguageKeys": names,
        "kubejsScriptNames": script_names,
        "readErrors": errors
    }


def export_catalog(profile, destination):
    destination = Path(destination)
    if destination.suffix.lower() != ".zip":
        raise ValueError("Output must be a ZIP file.")
    catalog = collect(profile)
    # Exclusive creation prevents accidental replacement of existing exports.
    with destination.open("xb") as output:
        try:
            with ZipFile(output, "w", ZIP_DEFLATED) as archive:
                entry = ZipInfo("catalog.json", (1980, 1, 1, 0, 0, 0))
                entry.compress_type = ZIP_DEFLATED
                archive.writestr(entry, json.dumps(catalog, ensure_ascii=True, indent=2, allow_nan=False).encode("utf-8"))
        except BaseException:
            output.close()
            destination.unlink(missing_ok=True)
            raise
    print(f"Catalog: {len(catalog['mods'])} mod JARs, {len(catalog['recipeResources'])} static recipe candidates, "
          f"{len(catalog['itemAndBlockLanguageKeys'])} language entries, {len(catalog['readErrors'])} read warnings.")
    print("Static inventory only. Review runtime recipes and registrations in the actual game before final approval.")
    return catalog


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("profile", type=Path, help="Create+ profile directory containing mods/")
    parser.add_argument("output", type=Path, help="New ZIP filename (must not exist)")
    args = parser.parse_args()
    try:
        export_catalog(args.profile, args.output)
    except (OSError, ValueError, BadZipFile) as error:
        parser.exit(1, f"Catalog export failed: {error}\n")


if __name__ == "__main__":
    main()
