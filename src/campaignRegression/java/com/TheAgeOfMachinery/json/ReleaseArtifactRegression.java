package com.TheAgeOfMachinery.json;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipInputStream;

/** Inspect the actual built mod and the separately distributed acceptance datapack. */
public final class ReleaseArtifactRegression
{
    public static void main(String[] args) throws Exception
    {
        Path jar = Path.of(args[0]);
        Path sourcePack = Path.of(args[1]);
        Path zip = Path.of(args[2]);

        try (var archive = FileSystems.newFileSystem(jar))
        {
            Path root = archive.getPath("/");
            String metadata = Files.readString(root.resolve("META-INF/neoforge.mods.toml"));
            require(!metadata.contains("${") && !metadata.contains("Example mod description."), "Unexpanded/example mod metadata.");
            require(metadata.contains("modId=\"theageofmachinery\"") && metadata.contains("modId=\"minecraft\"") && metadata.contains("modId=\"neoforge\"") && metadata.contains("modId=\"create\""), "Missing mod/dependency metadata.");
            require(metadata.contains("config=\"theageofmachinery.mixins.json\""), "Missing Mixin registration.");
            String mixinText = Files.readString(root.resolve("theageofmachinery.mixins.json"));
            var mixins = JsonParser.parseString(mixinText).getAsJsonObject();
            String mixinPackage = mixins.get("package").getAsString().replace('.', '/');

            for (var mixin : mixins.getAsJsonArray("mixins"))
            {
                require(Files.isRegularFile(root.resolve(mixinPackage + "/" + mixin.getAsString() + ".class")), "Missing compiled Mixin: " + mixin.getAsString());
            }

            for (String required : List.of("com/TheAgeOfMachinery/TheAgeofMachinery.class",
                "com/TheAgeOfMachinery/runtime/CampaignRuntime.class",
                "com/TheAgeOfMachinery/sync/client/journal/QuestJournalScreen.class",
                "assets/theageofmachinery/lang/en_us.json",
                "assets/theageofmachinery/textures/item/workshop_registrar.png",
                "assets/theageofmachinery/models/item/workshop_registrar.json",
                "data/theageofmachinery/recipe/workshop_registrar.json"))
            {
                require(Files.isRegularFile(root.resolve(required)), "Missing production entry: " + required);
            }

            var bundled = CampaignPackValidation.validate(root);
            require(bundled.manifest().quests().equals(List.of("theageofmachinery:prototype_first_workshop", "theageofmachinery:prototype_first_tools")), "Unexpected bundled campaign content.");

            try (var paths = Files.walk(root))
            {
                for (Path entry : paths.filter(Files::isRegularFile).toList())
                {
                    String name = entry.toString();
                    require(!name.endsWith("Regression.class") && !name.contains("/datapacks/") && !name.contains("/docs/tests/") && !name.contains("/quests/acceptance_") && !name.contains("/quests/foundations_") && !name.contains("/quests/scale_heat_") && !name.contains("/quests/movement_precision_") && !name.contains("/quests/factory_network_") && !name.endsWith(".zip") && !name.endsWith(".py") && !name.contains("/com/simibubi/create/"), "Development or third-party artifact leaked into mod JAR: " + name);
                }
            }
        }

        // Reading every entry with ZipInputStream checks ZIP integrity and duplicate entry names.
        require(!entries(jar).isEmpty(), "Mod JAR is empty.");
        Set<String> zipFiles = entries(zip);

        try (var archive = FileSystems.newFileSystem(zip))
        {
            var fixture = CampaignPackValidation.validate(archive.getPath("/"));
            require(fixture.manifest().quests().equals(List.of("theageofmachinery:acceptance_preparation", "theageofmachinery:acceptance_workshop")), "Acceptance manifest mismatch.");
            Set<String> sources = new HashSet<>();

            try (var paths = Files.walk(sourcePack))
            {
                for (Path source : paths.filter(Files::isRegularFile).toList())
                {
                    String name = sourcePack.relativize(source).toString().replace('\\', '/');
                    sources.add(name);
                    Path packaged = archive.getPath("/" + name);
                    require(ReleasePackParity.matches(source, packaged, name), "Acceptance ZIP is stale: " + name);
                }
            }

            require(sources.equals(zipFiles), "Unexpected acceptance ZIP entries.");
        }

        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar)));
        System.out.println("PASS: built mod metadata, compiled Mixins, client/runtime classes, registrar assets, bundled campaign, external acceptance ZIP parity and artifact isolation.");
        System.out.println("Release candidate mod SHA-256: " + digest);
    }

    private static Set<String> entries(Path archive) throws IOException
    {
        Set<String> names = new HashSet<>();

        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(archive)))
        {
            for (var entry = input.getNextEntry(); entry != null; entry = input.getNextEntry())
            {
                if (!entry.isDirectory())
                {
                    require(names.add(entry.getName()), "Duplicate archive entry: " + entry.getName());
                    input.transferTo(java.io.OutputStream.nullOutputStream());
                }
                input.closeEntry();
            }
        }

        return names;
    }

    private static void require(boolean valid, String reason)
    {
        if (!valid) throw new IllegalStateException(reason);
    }
}
