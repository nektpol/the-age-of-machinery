"""Offline authoring for the native TAM format v1. No Minecraft state is modified."""
from __future__ import annotations

import argparse
import json
import math
import re
import stat
import struct
import sys
import tempfile
from dataclasses import dataclass
from pathlib import Path, PurePosixPath
from zipfile import ZIP_DEFLATED, BadZipFile, ZipFile, ZipInfo

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = "data/theageofmachinery/campaigns/main.json"
CAMPAIGN_ID = "theageofmachinery:main"
PACK_FORMAT = 48
MAX_FILE = 16 * 1024 * 1024
MAX_TOTAL = 256 * 1024 * 1024
MAX_FILES = 10000
RESOURCE_ID = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")
PROCESSING_MACHINES = {"create:mechanical_press", "create:millstone", "create:crushing_wheel", "create:mechanical_mixer", "create:mechanical_saw", "create:deployer", "create:spout", "create:encased_fan"}
QUEST_SCHEMA = Draft202012Validator(json.loads((ROOT / "docs/schemas/quest.schema.json").read_text(encoding="utf-8-sig")))
MANIFEST_SCHEMA = Draft202012Validator(json.loads((ROOT / "docs/schemas/campaign.schema.json").read_text(encoding="utf-8-sig")))


def json_bytes(value):
    return (json.dumps(value, indent=2, ensure_ascii=False, allow_nan=False) + "\n").encode("utf-8")


def strict_json(data):
    def pairs(entries):
        result = {}
        for key, value in entries:
            if key in result:
                raise ValueError(f"Duplicate JSON property: {key}")
            result[key] = value
        return result

    def finite_number(value):
        number = float(value)
        if not math.isfinite(number):
            raise ValueError(f"Non-finite number: {value}")
        return number

    return json.loads(data.decode("utf-8-sig") if isinstance(data, bytes) else data,
                      object_pairs_hook=pairs, parse_float=finite_number, parse_constant=finite_number)


def safe_path(name):
    if not name or "\\" in name or ":" in name or any(ord(c) < 32 for c in name):
        raise ValueError(f"Unsafe pack entry: {name!r}")
    if any(part in {"", ".", ".."} or part.endswith((".", " ")) or re.fullmatch(r"(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\..*)?", part, re.IGNORECASE)
           or any(c in part for c in '<>"|?*') for part in name.split("/")):
        raise ValueError(f"Unsafe pack entry: {name!r}")
    return name


def quest_path(quest_id):
    if not isinstance(quest_id, str) or not RESOURCE_ID.fullmatch(quest_id):
        raise ValueError(f"Expected namespace:path quest ID: {quest_id!r}")
    namespace, path = quest_id.split(":", 1)
    if namespace in {".", ".."} or any(part in {"", ".", ".."} for part in path.split("/")):
        raise ValueError(f"Unsafe quest resource ID: {quest_id}")
    return safe_path(f"data/{namespace}/quests/{path}.json")


@dataclass(frozen=True)
class Diagnostic:
    severity: str
    file: str
    field: str
    message: str

    def __str__(self):
        return f"{self.severity.upper()} {self.file} {self.field}: {self.message}"


@dataclass
class Validation:
    diagnostics: list[Diagnostic]
    quests: list[dict]

    @property
    def valid(self):
        return not any(d.severity == "error" for d in self.diagnostics)

    def format(self):
        heading = "VALID" if self.valid else "INVALID"
        return "\n".join([f"{heading}: {len(self.quests)} parsed quests.", *(str(d) for d in self.diagnostics),
                          "Offline checks only: installed item/block IDs, active tags, recipes and gameplay need live runtime validation."])


def read_pack(source):
    """Read an entire folder or ZIP without extraction; reject ambiguous or unsafe paths."""
    source = Path(source)
    files = {}
    folded = set()
    total = 0

    def add(name, size, read):
        nonlocal total
        safe_path(name)
        if name.casefold() in folded:
            raise ValueError(f"Duplicate or case-conflicting pack entry: {name}")
        if size > MAX_FILE or total + size > MAX_TOTAL or len(files) >= MAX_FILES:
            raise ValueError(f"Pack size/file limit exceeded at {name}")
        data = read()
        if len(data) != size:
            raise ValueError(f"Pack file changed while reading: {name}")
        folded.add(name.casefold())
        files[name] = data
        total += size

    if source.is_dir():
        for path in sorted(source.rglob("*")):
            if path.is_symlink():
                raise ValueError(f"Symbolic links are not supported: {path}")
            if path.is_file():
                add(path.relative_to(source).as_posix(), path.stat().st_size, path.read_bytes)
    else:
        with ZipFile(source) as archive:
            for entry in archive.infolist():
                if entry.is_dir():
                    safe_path(entry.filename.rstrip("/"))
                    continue
                if stat.S_ISLNK(entry.external_attr >> 16):
                    raise ValueError(f"Symbolic links are not supported: {entry.filename}")
                add(entry.filename, entry.file_size, lambda e=entry: archive.read(e))
    for name in files:
        for parent in PurePosixPath(name).parents:
            if str(parent).casefold() in folded:
                raise ValueError(f"Pack path is both a file and directory: {parent}")
    return files


def empty_pack(description="The Age of Machinery — new campaign"):
    return {"pack.mcmeta": json_bytes({"pack": {"pack_format": PACK_FORMAT, "description": description}}),
            MANIFEST: json_bytes({"formatVersion": 1, "id": CAMPAIGN_ID, "quests": []})}


def field_path(parts):
    return "$" + "".join(f"[{part}]" if isinstance(part, int) else f".{part}" for part in parts)


def validate_pack(files):
    diagnostics = []
    quests = []

    def issue(file, field, message, severity="error"):
        diagnostics.append(Diagnostic(severity, file, field, message))

    def load(file):
        if file not in files:
            issue(file, "$", "Required file is missing.")
            return None
        try:
            return strict_json(files[file])
        except (ValueError, UnicodeError, RecursionError) as error:
            issue(file, "$", f"Malformed JSON: {error}")
            return None

    def schema(document, validator, file):
        errors = sorted(validator.iter_errors(document), key=lambda e: (e.json_path, e.message))
        for error in errors:
            # For tagged unions, report the most relevant branch instead of a generic oneOf error.
            if error.validator == "oneOf" and error.context:
                branches = {}
                for child in error.context:
                    branch = child.relative_schema_path[0]
                    branches.setdefault(branch, []).append(child)
                best = min(branches.values(), key=lambda group: (sum(e.validator in {"const", "enum"} for e in group), len(group)))
                for child in best:
                    issue(file, field_path(child.absolute_path), child.message)
            else:
                issue(file, field_path(error.absolute_path), error.message)
        return not errors

    metadata = load("pack.mcmeta")
    if metadata is not None:
        pack = metadata.get("pack") if isinstance(metadata, dict) else None
        if not isinstance(pack, dict) or type(pack.get("pack_format")) is not int or pack["pack_format"] != PACK_FORMAT:
            issue("pack.mcmeta", "$.pack.pack_format", f"Expected Minecraft 1.21.1 pack_format {PACK_FORMAT}.")
        if not isinstance(pack, dict) or "description" not in pack or not isinstance(pack["description"], (str, dict, list)):
            issue("pack.mcmeta", "$.pack.description", "Expected a pack description (text or component).")
    # JSON null is a parsed document, not a missing file.
    elif "pack.mcmeta" in files and not any(d.file == "pack.mcmeta" for d in diagnostics):
        issue("pack.mcmeta", "$", "Expected an object.")

    manifest = load(MANIFEST)
    if manifest is None:
        if not any(d.file == MANIFEST for d in diagnostics):
            issue(MANIFEST, "$", "Expected a manifest object.")
        return Validation(diagnostics, quests)
    if not schema(manifest, MANIFEST_SCHEMA, MANIFEST):
        return Validation(diagnostics, quests)
    if manifest["id"] != CAMPAIGN_ID:
        issue(MANIFEST, "$.id", f"Runtime expects {CAMPAIGN_ID}.")
    referenced = set()

    for index, quest_id in enumerate(manifest["quests"]):
        try:
            file = quest_path(quest_id)
        except ValueError as error:
            issue(MANIFEST, f"$.quests[{index}]", str(error))
            continue
        referenced.add(file)
        quest = load(file)
        if quest is None:
            if not any(d.file == file for d in diagnostics):
                issue(file, "$", "Expected a quest object.")
            continue
        if not schema(quest, QUEST_SCHEMA, file):
            continue
        quests.append(quest)
        if quest["id"] != quest_id:
            issue(file, "$.id", f"Embedded ID {quest['id']} does not match manifest/file ID {quest_id}.")
        for key in ("title", "description"):
            if not quest[key].strip():
                issue(file, "$." + key, "Text must not be blank.")

        seen = set()
        optional = set()
        mandatory = 0
        for n, objective in enumerate(quest["objectives"]):
            path = f"$.objectives[{n}]"
            objective_id = objective["id"]
            if objective_id in seen:
                issue(file, path + ".id", f"Duplicate objective ID: {objective_id}")
            seen.add(objective_id)
            if objective["optional"]:
                optional.add(objective_id)
            else:
                mandatory += 1
            if not objective["description"].strip():
                issue(file, path + ".description", "Text must not be blank.")
            for tier, hint in enumerate(objective.get("hints", [])):
                # Java String.length counts UTF-16 code units.
                if not hint.strip() or len(hint.encode("utf-16-le", errors="surrogatepass")) // 2 > 512:
                    issue(file, f"{path}.hints[{tier}]", "Expected 1–512 UTF-16 code units of nonblank hint text.")
            if "hints" not in objective:
                issue(file, path + ".hints", "No progressive hints authored.", "warning")
            trigger = objective["trigger"]
            if trigger["type"] == "KINETIC_ACTIVE":
                try:
                    speed = struct.unpack("f", struct.pack("f", trigger["minSpeed"]))[0]
                    if not math.isfinite(speed) or speed <= 0:
                        raise ValueError()
                except (OverflowError, ValueError, struct.error):
                    issue(file, path + ".trigger.minSpeed", "Must be positive and representable as a finite Java float.")
            if trigger["type"] == "MANUAL":
                issue(file, path + ".trigger", "MANUAL has no ordinary gameplay event; verify a deliberate completion mechanism.", "warning")
            if trigger["type"] == "MACHINE_PROCESS" and trigger["machine"] not in PROCESSING_MACHINES:
                issue(file, path + ".trigger.machine", "No known production adapter in the current mod; verify actual gameplay support.", "warning")

        if not mandatory:
            issue(file, "$.objectives", "A quest must contain at least one mandatory objective.")
        used_rewards = set()
        groups = [("$.rewards.main", quest["rewards"]["main"])]
        for objective_id, rewards in quest["rewards"].get("optional", {}).items():
            path = "$.rewards.optional." + objective_id
            if objective_id not in optional:
                issue(file, path, f"Unknown or mandatory objective: {objective_id}")
            groups.append((path, rewards))
        for path, rewards in groups:
            for n, reward in enumerate(rewards):
                if reward["id"] in used_rewards:
                    issue(file, f"{path}[{n}].id", f"Duplicate reward ID: {reward['id']}")
                used_rewards.add(reward["id"])

    for file in sorted(files):
        if re.fullmatch(r"data/[^/]+/quests/.+\.json", file) and file not in referenced:
            issue(file, "$", "Quest is not in the active manifest and will not be played.", "warning")
    return Validation(diagnostics, quests)


def progression(validation):
    """Author-only visualization of actual linear quest dependencies, not invented branching."""
    if not validation.valid:
        raise ValueError("Fix campaign errors before generating the progression report.")
    lines = ["Campaign progression (manual Advance after mandatory objectives)", ""]
    for index, quest in enumerate(validation.quests):
        if index:
            lines.extend(["       ↓ Manual advance", ""])
        lines.append(f"{index + 1}. {quest['title']}  [{quest['id']}]")
        for objective in quest["objectives"]:
            trigger = objective["trigger"]
            target = trigger.get("machine", trigger.get("item", ""))
            if "output" in trigger:
                target += " → " + trigger["output"]
            if trigger["type"] == "MACHINE_TRANSFER":
                target += " delivers " + trigger["item"]
            if trigger["type"] == "MACHINE_FLUID_TRANSFER":
                target += " delivers " + trigger["fluid"] + " (mB)"
            if "minSpeed" in trigger:
                target += f" ≥ {trigger['minSpeed']} RPM"
            gate = "OPTIONAL" if objective["optional"] else "REQUIRED"
            lines.append(f"   {gate}: {objective['description']} ×{objective['requiredAmount']} ({trigger['type']} {target})")
            if objective.get("ingredients"):
                lines.append("      Materials: " + ", ".join(f"{i['amount']} × {i.get('item', '#' + i.get('tag', ''))}" for i in objective["ingredients"]))
            bonuses = quest["rewards"].get("optional", {}).get(objective["id"], [])
            if bonuses:
                lines.append("      Bonus: " + reward_summary(bonuses))
        lines.append("   Completion rewards: " + reward_summary(quest["rewards"]["main"]))
    return "\n".join(lines)


def reward_summary(rewards):
    return ", ".join(f"{r['amount']} {'XP' if r['type'] == 'EXPERIENCE' else r['item']}" for r in rewards) or "None"


def export_pack(files, destination):
    """Export a complete validated pack; never overwrite existing files."""
    result = validate_pack(files)
    if not result.valid:
        raise ValueError(result.format())
    destination = Path(destination)
    if destination.suffix.lower() != ".zip":
        raise ValueError("Datapack export must end in .zip.")
    if destination.exists():
        raise FileExistsError(f"Destination already exists: {destination}. Choose a new filename.")
    # Stage in the target directory and exclusively create the final name.
    with tempfile.TemporaryFile(dir=destination.parent) as staged:
        with ZipFile(staged, "w", ZIP_DEFLATED) as archive:
            for name in sorted(files):
                info = ZipInfo(safe_path(name), (1980, 1, 1, 0, 0, 0))
                info.compress_type = ZIP_DEFLATED
                archive.writestr(info, files[name])
        staged.seek(0)
        with destination.open("xb") as output:
            try:
                while chunk := staged.read(1024 * 1024):
                    output.write(chunk)
            except BaseException:
                output.close()
                destination.unlink(missing_ok=True)
                raise
    return result


def save_draft(files, destination):
    """Save an editable copy (even invalid) without modifying the source or existing directory."""
    destination = Path(destination)
    for name in files:
        safe_path(name)
    destination.mkdir()
    for name, data in files.items():
        path = destination.joinpath(*PurePosixPath(safe_path(name)).parts)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)


def new_quest(quest_id):
    quest_path(quest_id)
    return {"formatVersion": 1, "id": quest_id, "title": "New quest", "description": "Describe the engineering goal.",
            "objectives": [objective_template("PICKUP_ITEM", "gather_material")], "rewards": {"main": []}}


def objective_template(kind, objective_id):
    if kind not in {"MANUAL", "PICKUP_ITEM", "CRAFT_ITEM", "KINETIC_ACTIVE", "MACHINE_PROCESS", "MACHINE_TRANSFER", "MACHINE_FLUID_TRANSFER"}:
        raise ValueError(f"Unsupported trigger: {kind}")
    trigger = {"type": kind}
    if kind in {"CRAFT_ITEM", "PICKUP_ITEM"}:
        trigger["item"] = "minecraft:stick"
    if kind in {"KINETIC_ACTIVE", "MACHINE_PROCESS"}:
        trigger["machine"] = "create:mechanical_press"
    if kind == "KINETIC_ACTIVE":
        trigger["minSpeed"] = 16
    if kind == "MACHINE_PROCESS":
        trigger["output"] = "create:iron_sheet"
    if kind == "MACHINE_TRANSFER":
        trigger["machine"] = "create:mechanical_arm"
        trigger["item"] = "minecraft:iron_ingot"
    if kind == "MACHINE_FLUID_TRANSFER":
        trigger["machine"] = "create:mechanical_pump"
        trigger["fluid"] = "minecraft:water"
    objective = {"id": objective_id, "description": "Describe this objective.", "requiredAmount": 1, "optional": False, "trigger": trigger}
    if kind == "CRAFT_ITEM":
        objective["ingredients"] = [{"item": "minecraft:oak_planks", "amount": 2}]
    return objective


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    for name in ("validate", "report", "export"):
        command = sub.add_parser(name)
        command.add_argument("source", type=Path)
        if name == "export":
            command.add_argument("destination", type=Path)
    editor = sub.add_parser("edit")
    editor.add_argument("source", type=Path, nargs="?")
    args = parser.parse_args()
    try:
        if args.command == "edit":
            from campaign_editor import launch
            launch(args.source)
            return 0
        files = read_pack(args.source)
        result = validate_pack(files)
        if args.command == "validate" or not result.valid:
            print(result.format())
        elif args.command == "report":
            print(progression(result))
            for diagnostic in result.diagnostics:
                print(diagnostic, file=sys.stderr)
        else:
            export_pack(files, args.destination)
            print(result.format())
            print(f"Exported: {args.destination}")
        return 0 if result.valid else 1
    except (OSError, ValueError, BadZipFile, RuntimeError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
