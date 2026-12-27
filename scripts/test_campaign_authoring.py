"""Meaningful native datapack validation, editing and export regression."""
import copy
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

from campaign_authoring import (MANIFEST, ROOT, empty_pack, export_pack, json_bytes, new_quest, objective_template,
                                progression, quest_path, read_pack, save_draft, strict_json, validate_pack)


class CampaignAuthoringTests(unittest.TestCase):
    def setUp(self):
        self.files = read_pack(ROOT / "datapacks/tam_create_workshop")
        self.manifest = strict_json(self.files[MANIFEST])
        self.first = self.manifest["quests"][0]
        self.first_path = quest_path(self.first)
        self.quest = strict_json(self.files[self.first_path])

    def set_quest(self, quest):
        self.files[self.first_path] = json_bytes(quest)

    def test_existing_campaign_reorder_add_export_roundtrip(self):
        original = dict(self.files)
        self.assertTrue(validate_pack(self.files).valid)
        self.assertEqual(len(validate_pack(self.files).quests), 8)
        self.manifest["quests"].reverse()
        quest_id = "custom:chapter/assembly"
        quest = new_quest(quest_id)
        quest["title"] = "Workshop extension"
        objective = objective_template("MACHINE_PROCESS", "sheet")
        objective["optional"] = True
        objective["hints"] = ["General clue", "Specific direction", "Explicit solution"]
        quest["objectives"].append(objective)
        quest["rewards"] = {"main": [{"id": "xp", "type": "EXPERIENCE", "amount": 5}],
                            "optional": {"sheet": [{"id": "bonus", "type": "ITEM", "item": "minecraft:iron_ingot", "amount": 2}]}}
        self.manifest["quests"].append(quest_id)
        self.files[MANIFEST] = json_bytes(self.manifest)
        self.files[quest_path(quest_id)] = json_bytes(quest)
        self.files["data/custom/tags/item/materials.json"] = b'{"values":["minecraft:iron_ingot"]}'
        self.files["notes.txt"] = b"Author notes"
        result = validate_pack(self.files)
        self.assertTrue(result.valid, result.format())
        self.assertEqual([q["id"] for q in result.quests], self.manifest["quests"])
        report = progression(result)
        self.assertIn("Manual advance", report)
        self.assertIn("OPTIONAL:", report)
        self.assertIn("Bonus: 2 minecraft:iron_ingot", report)
        self.assertIn("create:mechanical_press → create:iron_sheet", report)
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp)
            first, second = path / "a.zip", path / "b.zip"
            export_pack(self.files, first)
            export_pack(self.files, second)
            self.assertEqual(first.read_bytes(), second.read_bytes())
            self.assertEqual(read_pack(first), self.files)
            with self.assertRaises(FileExistsError):
                export_pack(self.files, first)
            save_draft(self.files, path / "draft")
            self.assertEqual(read_pack(path / "draft"), self.files)
            with self.assertRaises(FileExistsError):
                save_draft(self.files, path / "draft")
        self.assertEqual(read_pack(ROOT / "datapacks/tam_create_workshop"), original)

    def test_invalid_export_and_actual_diagnostics(self):
        self.quest["objectives"][0]["requiredAmount"] = 0
        self.set_quest(self.quest)
        missing = quest_path(self.manifest["quests"][1])
        del self.files[missing]
        result = validate_pack(self.files)
        self.assertFalse(result.valid)
        message = result.format()
        self.assertIn(self.first_path, message)
        self.assertIn("requiredAmount", message)
        self.assertIn(missing, message)
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "invalid.zip"
            with self.assertRaises(ValueError):
                export_pack(self.files, path)
            self.assertFalse(path.exists())

    def test_cross_document_invariants(self):
        for change, expected in [
            (lambda q: q.update(id="custom:wrong"), "does not match"),
            (lambda q: q["objectives"].append(copy.deepcopy(q["objectives"][0])), "Duplicate objective ID"),
            (lambda q: [o.update(optional=True) for o in q["objectives"]], "at least one mandatory"),
            (lambda q: q["rewards"].setdefault("optional", {}).update(missing=[]), "Unknown or mandatory"),
            (lambda q: q["rewards"]["main"].append(copy.deepcopy(q["rewards"]["main"][0])), "Duplicate reward ID"),
            (lambda q: q.update(title="  "), "must not be blank"),
        ]:
            with self.subTest(expected=expected):
                quest = copy.deepcopy(self.quest)
                change(quest)
                self.set_quest(quest)
                result = validate_pack(self.files)
                self.assertFalse(result.valid)
                self.assertIn(expected, result.format())

    def test_strict_json_and_runtime_float_hint_rules(self):
        for data in [b'{"x":1,"x":2}', b'{"x":NaN}', b'{"x":1e9999}', b'// comment\n{}', b'{}{}']:
            with self.assertRaises(ValueError):
                strict_json(data)
        for speed in [1e-100, 1e100]:
            quest = copy.deepcopy(self.quest)
            objective = objective_template("KINETIC_ACTIVE", "power")
            objective["trigger"]["minSpeed"] = speed
            quest["objectives"].append(objective)
            self.set_quest(quest)
            self.assertIn("finite Java float", validate_pack(self.files).format())
        quest = copy.deepcopy(self.quest)
        quest["objectives"][0]["hints"] = ["🙂" * 300, "two", "three"]
        self.set_quest(quest)
        self.assertIn("UTF-16", validate_pack(self.files).format())

    def test_unsafe_zip_and_unreferenced_quest(self):
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "unsafe.zip"
            with ZipFile(path, "w") as archive:
                archive.writestr("../outside.json", "{}")
            with self.assertRaises(ValueError):
                read_pack(path)
        with self.assertRaises(ValueError):
            quest_path("custom:../escape")
        self.files[quest_path("custom:unused")] = json_bytes(new_quest("custom:unused"))
        self.assertTrue(validate_pack(self.files).valid)
        self.assertIn("not in the active manifest", validate_pack(self.files).format())

    def test_movement_and_precision_preserves_campaign_and_verified_output_goals(self):
        previous = read_pack(ROOT / "datapacks/tam_scale_and_heat")
        combined = read_pack(ROOT / "datapacks/tam_movement_and_precision")
        result = validate_pack(combined)
        self.assertTrue(result.valid, result.format())
        self.assertFalse(result.diagnostics, result.format())
        self.assertEqual(len(result.quests), 13)
        self.assertEqual(strict_json(combined[MANIFEST])["quests"][:9], strict_json(previous[MANIFEST])["quests"])
        for name, contents in previous.items():
            if "/quests/" in name:
                self.assertEqual(combined[name], contents, name)
        archive = ROOT / "docs/datapacks/The_Age_of_Machinery_2.20.3_Movement_and_Precision_Draft.zip"
        exported = read_pack(archive)
        self.assertEqual(exported.keys(), combined.keys())
        for name, contents in combined.items():
            # Git on Windows may check out native JSON with CRLF.
            self.assertEqual(exported[name].replace(b"\r\n", b"\n"), contents.replace(b"\r\n", b"\n"), name)
        objectives = [objective for quest in result.quests[-4:] for objective in quest["objectives"]]
        self.assertEqual(len(objectives), 11)
        self.assertEqual(sum(not objective["optional"] for objective in objectives), 5)
        self.assertTrue(all(len(objective["hints"]) == 3 for objective in objectives))
        mandatory_processing = {(objective["trigger"]["machine"], objective["trigger"]["output"], objective["requiredAmount"])
                                for objective in objectives if not objective["optional"] and objective["trigger"]["type"] == "MACHINE_PROCESS"}
        self.assertEqual(mandatory_processing, {("create:mechanical_saw", "create:shaft", 12),
                                                ("create:deployer", "create:andesite_casing", 2),
                                                ("create:deployer", "create:precision_mechanism", 1)})
        arm = next(objective for objective in objectives if objective["id"] == "arm")
        self.assertTrue(arm["optional"])
        self.assertEqual(arm["trigger"], {"type": "CRAFT_ITEM", "item": "create:mechanical_arm"})

    def test_arm_transfer_schema_and_export(self):
        pack = read_pack(ROOT / "datapacks/tam_arm_acceptance")
        validated = validate_pack(pack)
        self.assertTrue(validated.valid, validated.format())
        self.assertFalse(validated.diagnostics, validated.format())
        objective = validated.quests[0]["objectives"][0]
        self.assertEqual(objective["trigger"], objective_template("MACHINE_TRANSFER", "arm")["trigger"])
        self.assertIn("create:mechanical_arm delivers minecraft:iron_ingot", progression(validated))
        archive = read_pack(ROOT / "docs/tests/The_Age_of_Machinery_2.20.3_Arm_Acceptance.zip")
        self.assertEqual(archive.keys(), pack.keys())
        for name, content in pack.items():
            self.assertEqual(archive[name].replace(b"\r\n", b"\n"), content.replace(b"\r\n", b"\n"))
        path = quest_path(validated.quests[0]["id"])
        for bad in [{"type": "MACHINE_TRANSFER", "machine": "create:mechanical_press", "item": "minecraft:iron_ingot"},
                    {"type": "MACHINE_TRANSFER", "machine": "create:mechanical_arm", "output": "minecraft:iron_ingot"},
                    {"type": "MACHINE_TRANSFER", "machine": "create:mechanical_arm", "item": "minecraft:iron_ingot", "minSpeed": 16}]:
            quest = copy.deepcopy(validated.quests[0])
            quest["objectives"][0]["trigger"] = bad
            invalid = dict(pack)
            invalid[path] = json_bytes(quest)
            self.assertFalse(validate_pack(invalid).valid)

    def test_fluid_schema_and_export(self):
        pack = read_pack(ROOT / "datapacks/tam_fluid_acceptance")
        validated = validate_pack(pack)
        self.assertTrue(validated.valid, validated.format())
        self.assertFalse(validated.diagnostics, validated.format())
        objective = validated.quests[0]["objectives"][0]
        self.assertEqual(objective["requiredAmount"], 2000)
        self.assertEqual(objective["trigger"], objective_template("MACHINE_FLUID_TRANSFER", "water")["trigger"])
        self.assertIn("create:mechanical_pump delivers minecraft:water (mB)", progression(validated))
        archive = read_pack(ROOT / "docs/tests/The_Age_of_Machinery_2.20.3_Fluid_Acceptance.zip")
        self.assertEqual(archive.keys(), pack.keys())
        for name, content in pack.items():
            self.assertEqual(archive[name].replace(b"\r\n", b"\n"), content.replace(b"\r\n", b"\n"))
        path = quest_path(validated.quests[0]["id"])
        for bad in [{"type": "MACHINE_FLUID_TRANSFER", "machine": "create:mechanical_arm", "fluid": "minecraft:water"},
                    {"type": "MACHINE_FLUID_TRANSFER", "machine": "create:mechanical_pump", "fluid": "minecraft:empty"},
                    {"type": "MACHINE_FLUID_TRANSFER", "machine": "create:mechanical_pump", "item": "minecraft:water"}]:
            quest = copy.deepcopy(validated.quests[0])
            quest["objectives"][0]["trigger"] = bad
            invalid = dict(pack)
            invalid[path] = json_bytes(quest)
            self.assertFalse(validate_pack(invalid).valid)

    def test_fan_processing_fixture(self):
        pack = read_pack(ROOT / "datapacks/tam_fan_acceptance")
        validated = validate_pack(pack)
        self.assertTrue(validated.valid, validated.format())
        self.assertFalse(validated.diagnostics, validated.format())
        objectives = validated.quests[0]["objectives"]
        self.assertEqual([(o["trigger"], o["requiredAmount"]) for o in objectives],
                         [({"type": "MACHINE_PROCESS", "machine": "create:encased_fan", "output": item}, amount)
                          for item, amount in [("minecraft:iron_nugget", 18), ("minecraft:cooked_beef", 2),
                                               ("minecraft:iron_ingot", 2), ("minecraft:soul_sand", 2)]])
        archive = read_pack(ROOT / "docs/tests/The_Age_of_Machinery_2.20.3_Fan_Acceptance.zip")
        self.assertEqual(archive.keys(), pack.keys())
        for name, content in pack.items():
            self.assertEqual(archive[name].replace(b"\r\n", b"\n"), content.replace(b"\r\n", b"\n"))

    def test_factory_network_preserves_existing_chapters_and_real_operation_goals(self):
        previous = read_pack(ROOT / "datapacks/tam_movement_and_precision")
        combined = read_pack(ROOT / "datapacks/tam_factory_network")
        result = validate_pack(combined)
        self.assertTrue(result.valid, result.format())
        self.assertFalse(result.diagnostics, result.format())
        self.assertEqual(len(result.quests), 19)
        self.assertEqual(strict_json(combined[MANIFEST])["quests"][:13], strict_json(previous[MANIFEST])["quests"])
        for name, contents in previous.items():
            if "/quests/" in name:
                self.assertEqual(combined[name], contents, name)
        archive = read_pack(ROOT / "docs/datapacks/The_Age_of_Machinery_2.20.3_Factory_Network_Draft.zip")
        self.assertEqual(archive.keys(), combined.keys())
        for name, contents in combined.items():
            self.assertEqual(archive[name].replace(b"\r\n", b"\n"), contents.replace(b"\r\n", b"\n"), name)
        objectives = [o for quest in result.quests[-6:] for o in quest["objectives"]]
        self.assertEqual(len(objectives), 21)
        self.assertEqual(sum(not o["optional"] for o in objectives), 10)
        self.assertTrue(all(len(o["hints"]) == 3 for o in objectives))
        mandatory = [o for o in objectives if not o["optional"]]
        mandatory_processing = {(o["trigger"]["machine"], o["trigger"]["output"], o["requiredAmount"]) for o in mandatory if o["trigger"]["type"] == "MACHINE_PROCESS"}
        self.assertEqual(mandatory_processing, {
            ("create:crushing_wheel", "create:crushed_raw_iron", 2),
            ("create:encased_fan", "minecraft:iron_nugget", 18),
            ("create:encased_fan", "minecraft:iron_ingot", 2),
            ("create:mechanical_press", "create:blaze_cake_base", 2),
            ("create:spout", "create:blaze_cake", 2),
            ("create:mechanical_mixer", "create:pulp", 4),
            ("create:mechanical_press", "create:cardboard", 4)})
        self.assertEqual([(o["trigger"], o["requiredAmount"]) for o in mandatory if o["trigger"]["type"] == "MACHINE_FLUID_TRANSFER"],
                         [({"type": "MACHINE_FLUID_TRANSFER", "machine": "create:mechanical_pump", "fluid": "minecraft:water"}, 2000)])
        self.assertEqual([(o["trigger"], o["requiredAmount"]) for o in mandatory if o["trigger"]["type"] == "MACHINE_TRANSFER"],
                         [({"type": "MACHINE_TRANSFER", "machine": "create:mechanical_arm", "item": "minecraft:iron_ingot"}, 8)])
        self.assertEqual([(o["trigger"], o["requiredAmount"]) for o in mandatory if o["trigger"]["type"] == "CRAFT_ITEM"],
                         [({"type": "CRAFT_ITEM", "item": "create:packager"}, 1)])
        self.assertEqual({o["trigger"]["output"] for o in objectives if o["optional"] and o["trigger"]["type"] == "MACHINE_PROCESS"},
                         {"minecraft:soul_sand", "minecraft:cooked_beef", "minecraft:honey_bottle"})
        self.assertTrue(all(o["optional"] and o["trigger"]["type"] == "CRAFT_ITEM" for o in objectives if o["id"] in {"steam_engine", "stock_link", "stock_ticker"}))

    def test_cli_and_draft_workflow(self):
        with tempfile.TemporaryDirectory() as temp:
            draft = Path(temp) / "draft"
            save_draft(empty_pack(), draft)
            self.assertFalse(validate_pack(read_pack(draft)).valid)
            script = ROOT / "scripts/campaign_authoring.py"
            failed = subprocess.run([sys.executable, str(script), "validate", str(draft)], capture_output=True, text=True, encoding="utf-8")
            self.assertEqual(failed.returncode, 1)
            success = subprocess.run([sys.executable, str(script), "validate", str(ROOT / "datapacks/tam_create_workshop")],
                                     capture_output=True, text=True, encoding="utf-8")
            self.assertEqual(success.returncode, 0)
            self.assertIn("VALID: 8", success.stdout)


if __name__ == "__main__":
    unittest.main()
