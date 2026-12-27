import json
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

from campaign_catalog import collect, export_catalog


class CampaignCatalogTests(unittest.TestCase):
    def test_static_sources_preserve_candidates_and_exclude_private_data(self):
        with tempfile.TemporaryDirectory() as tmp:
            profile = Path(tmp) / "profile"
            mods = profile / "mods"
            mods.mkdir(parents=True)
            recipe = "data/create/recipe/pressing/iron_sheet.json"
            with ZipFile(mods / "create.jar", "w") as archive:
                archive.writestr(recipe, json.dumps({"type": "create:pressing", "results": [{"id": "create:iron_sheet"}]}))
                archive.writestr("assets/create/lang/en_us.json", json.dumps({"item.create.iron_sheet": "Iron Sheet", "gui.secret": "omitted"}))
                archive.writestr("data/create/recipe/bad.json", "{")
            with ZipFile(mods / "addon.jar", "w") as archive:
                archive.writestr(recipe, json.dumps({"type": "create:pressing", "results": [{"id": "create:iron_sheet", "count": 2}]}))
            override = profile / "kubejs" / recipe
            override.parent.mkdir(parents=True)
            override.write_text(json.dumps({"type": "create:pressing", "results": [{"id": "create:iron_sheet", "count": 3}]}))
            script = profile / "kubejs" / "server_scripts" / "override.js"
            script.parent.mkdir()
            script.write_text("not copied")
            (profile / "options.txt").write_text("private options not copied")
            output = Path(tmp) / "catalog.zip"
            catalog = export_catalog(profile, output)
            self.assertEqual(len(catalog["recipeResources"]), 3)
            self.assertEqual({entry["id"] for entry in catalog["recipeResources"]}, {"create:pressing/iron_sheet"})
            self.assertEqual({entry["source"] for entry in catalog["recipeResources"]}, {"mods/create.jar", "mods/addon.jar", "kubejs"})
            self.assertEqual(len(catalog["readErrors"]), 1)
            self.assertEqual(len(catalog["itemAndBlockLanguageKeys"]), 1)
            self.assertEqual(catalog["kubejsScriptNames"], ["kubejs/server_scripts/override.js"])
            with ZipFile(output) as archive:
                self.assertEqual(archive.namelist(), ["catalog.json"])
                data = archive.read("catalog.json")
                self.assertNotIn(b"private options", data)
                self.assertNotIn(b"not copied", data)
                self.assertEqual(json.loads(data), catalog)
            with self.assertRaises(FileExistsError):
                export_catalog(profile, output)

    def test_reject_empty_or_missing_profile(self):
        with tempfile.TemporaryDirectory() as tmp:
            with self.assertRaises(ValueError):
                collect(tmp)
            (Path(tmp) / "mods").mkdir()
            with self.assertRaises(ValueError):
                collect(tmp)


if __name__ == "__main__":
    unittest.main()
