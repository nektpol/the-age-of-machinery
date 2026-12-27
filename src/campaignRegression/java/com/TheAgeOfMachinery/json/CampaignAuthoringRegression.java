package com.TheAgeOfMachinery.json;

import net.minecraft.resources.ResourceLocation;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class CampaignAuthoringRegression
{
    public static void main(String[] args) throws Exception
    {
        Path root = Path.of(args[0], "datapacks/tam_create_workshop");
        var documents = CampaignPackValidation.validate(root);
        require(documents.manifest().quests().size() == 8, "Actual chapter did not parse.");

        String manifest = Files.readString(root.resolve("data/theageofmachinery/campaigns/main.json"));
        String first = Files.readString(root.resolve("data/theageofmachinery/quests/prototype_first_workshop.json"));
        ResourceLocation firstId = Objects.requireNonNull(ResourceLocation.parse("theageofmachinery:prototype_first_workshop"));
        reject(firstId, first.replaceFirst("\"requiredAmount\"\\s*:\\s*16", "\"requiredAmount\":0"), "requiredAmount");
        reject(firstId, first.replaceFirst("\"formatVersion\"\\s*:\\s*1", "\"formatVersion\":1,\"formatVersion\":1"), "Duplicate JSON property");
        reject(firstId, first + "{}", "JSON");
        reject(firstId, "// invalid comment\n" + first, "Malformed JSON");
        reject(firstId, first.replaceFirst("\"formatVersion\"", "formatVersion"), "Malformed JSON");

        try
        {
            CampaignDocumentLoader.read(file -> {
                if (file.getPath().equals("campaigns/main.json")) return manifest;
                if (file.getPath().equals("quests/prototype_first_workshop.json")) return first.replaceFirst("\"requiredAmount\"\\s*:\\s*16", "\"requiredAmount\":0");
                if (file.getPath().equals("quests/prototype_first_tools.json")) throw new IllegalArgumentException("Fixture file missing.");
                try
                {
                    return Files.readString(root.resolve("data/" + file.getNamespace() + "/" + file.getPath()));
                }
                catch (java.io.IOException exception)
                {
                    throw new java.io.UncheckedIOException(exception);
                }
            });
            throw new AssertionError("Invalid campaign accepted.");
        }
        catch (IllegalArgumentException expected)
        {
            require(expected.getMessage().contains("2 invalid or missing quest resource"), "Errors were not aggregated.");
            require(expected.getMessage().contains("prototype_first_workshop.json") && expected.getMessage().contains("requiredAmount"), "Missing field diagnostics.");
            require(expected.getMessage().contains("prototype_first_tools.json") && expected.getSuppressed().length == 2, "Missing source/cause diagnostics.");
        }

        verifyDrafts(Path.of(args[0]));
        verifyArmTrigger(Path.of(args[0]));
        verifyFluidTrigger(Path.of(args[0]));
        verifyFanTrigger(Path.of(args[0]));

        System.out.println("PASS: strict JSON, duplicate keys, trailing content, invalid quantities and aggregated resource diagnostics.");
    }

    private static void verifyArmTrigger(Path project) throws Exception
    {
        Path fixture = project.resolve("datapacks/tam_arm_acceptance/data/theageofmachinery/quests/acceptance_arm.json");
        String json = Files.readString(fixture);
        ResourceLocation id = ResourceLocation.parse("theageofmachinery:acceptance_arm");
        var parsed = CampaignJsonParser.parseQuest(id, json);
        var trigger = parsed.quest().objectives().getFirst().trigger();

        require(trigger.equals(com.TheAgeOfMachinery.quest.ObjectiveTrigger.machineTransfer("create:mechanical_arm", "minecraft:iron_ingot")), "Transfer trigger did not preserve the exact machine/item.");
        reject(id, json.replace("create:mechanical_arm", "create:mechanical_press"), ".trigger.machine");
        reject(id, json.replace("\"item\": \"minecraft:iron_ingot\"", "\"output\": \"minecraft:iron_ingot\""), ".trigger.output");
        reject(id, json.replace("\"item\": \"minecraft:iron_ingot\"", "\"minSpeed\": 16"), ".trigger.minSpeed");
        System.out.println("PASS: strict Mechanical Arm transfer trigger parsing and unsupported field/machine rejection.");
    }

    private static void verifyFanTrigger(Path project) throws Exception
    {
        Path fixture = project.resolve("datapacks/tam_fan_acceptance/data/theageofmachinery/quests/acceptance_fan.json");
        var parsed = CampaignJsonParser.parseQuest(ResourceLocation.parse("theageofmachinery:acceptance_fan"), Files.readString(fixture));
        var objectives = parsed.quest().objectives();
        var outputs = List.of("minecraft:iron_nugget", "minecraft:cooked_beef", "minecraft:iron_ingot", "minecraft:soul_sand");
        require(objectives.size() == outputs.size(), "Fan acceptance lost a processing mode.");
        for (int i = 0; i < outputs.size(); i++)
        {
            require(objectives.get(i).trigger().equals(com.TheAgeOfMachinery.quest.ObjectiveTrigger.machineProcess("create:encased_fan", outputs.get(i))), "Fan trigger lost its exact output.");
        }
        System.out.println("PASS: all four fan fixture outputs use the existing machine processing trigger.");
    }

    private static void verifyFluidTrigger(Path project) throws Exception
    {
        Path fixture = project.resolve("datapacks/tam_fluid_acceptance/data/theageofmachinery/quests/acceptance_fluid.json");
        String json = Files.readString(fixture);
        ResourceLocation id = ResourceLocation.parse("theageofmachinery:acceptance_fluid");
        var parsed = CampaignJsonParser.parseQuest(id, json);
        require(parsed.quest().objectives().getFirst().trigger().equals(com.TheAgeOfMachinery.quest.ObjectiveTrigger.machineFluidTransfer("create:mechanical_pump", "minecraft:water")), "Fluid trigger did not preserve the exact resource.");
        reject(id, json.replace("create:mechanical_pump", "create:mechanical_press"), ".trigger.machine");
        reject(id, json.replace("minecraft:water", "minecraft:empty"), ".trigger.fluid");
        reject(id, json.replace("\"fluid\": \"minecraft:water\"", "\"item\": \"minecraft:water\""), ".trigger.item");
        System.out.println("PASS: strict fluid trigger and unsupported machine/field/empty fluid rejection.");
    }

    private static void verifyDrafts(Path project) throws Exception
    {
        Path foundations = project.resolve("datapacks/tam_foundations");
        Path combined = project.resolve("datapacks/tam_scale_and_heat");
        Path precision = project.resolve("datapacks/tam_movement_and_precision");
        Path factory = project.resolve("datapacks/tam_factory_network");
        var firstChapter = List.of("theageofmachinery:foundations_workbench", "theageofmachinery:foundations_rotation",
            "theageofmachinery:foundations_metal", "theageofmachinery:foundations_mill", "theageofmachinery:foundations_mixing");
        var bothChapters = new ArrayList<>(firstChapter);
        bothChapters.addAll(List.of("theageofmachinery:scale_heat_brass", "theageofmachinery:scale_heat_steel",
            "theageofmachinery:scale_heat_crushing", "theageofmachinery:scale_heat_bronze"));
        verifyDraft(foundations, project.resolve("docs/datapacks/The_Age_of_Machinery_2.20_Foundations_Draft.zip"), firstChapter, "Foundations");
        verifyDraft(combined, project.resolve("docs/datapacks/The_Age_of_Machinery_2.20.3_Scale_and_Heat_Draft.zip"), bothChapters, "Foundations and Scale and Heat");

        var threeChapters = new ArrayList<>(bothChapters);
        threeChapters.addAll(List.of("theageofmachinery:movement_precision_saw", "theageofmachinery:movement_precision_transport",
            "theageofmachinery:movement_precision_deployer", "theageofmachinery:movement_precision_precision"));
        verifyDraft(precision, project.resolve("docs/datapacks/The_Age_of_Machinery_2.20.3_Movement_and_Precision_Draft.zip"), threeChapters, "Foundations, Scale and Heat and Movement and Precision");

        var fourChapters = new ArrayList<>(threeChapters);
        fourChapters.addAll(List.of("theageofmachinery:factory_network_washing", "theageofmachinery:factory_network_heat",
            "theageofmachinery:factory_network_fluids", "theageofmachinery:factory_network_filling",
            "theageofmachinery:factory_network_arm", "theageofmachinery:factory_network_packaging"));
        verifyDraft(factory, project.resolve("docs/datapacks/The_Age_of_Machinery_2.20.3_Factory_Network_Draft.zip"), fourChapters, "Foundations through The Factory Network");

        verifyDraft(project.resolve("datapacks/tam_fan_acceptance"), project.resolve("docs/tests/The_Age_of_Machinery_2.20.3_Fan_Acceptance.zip"), List.of("theageofmachinery:acceptance_fan"), "Fan acceptance");

        verifyDraft(project.resolve("datapacks/tam_fluid_acceptance"), project.resolve("docs/tests/The_Age_of_Machinery_2.20.3_Fluid_Acceptance.zip"), List.of("theageofmachinery:acceptance_fluid"), "Fluid acceptance");

        verifyDraft(project.resolve("datapacks/tam_arm_acceptance"), project.resolve("docs/tests/The_Age_of_Machinery_2.20.3_Arm_Acceptance.zip"), List.of("theageofmachinery:acceptance_arm"), "Arm acceptance");

        verifyDraft(project.resolve("datapacks/tam_precision_acceptance"), project.resolve("docs/tests/The_Age_of_Machinery_2.20.3_Precision_Acceptance.zip"), List.of("theageofmachinery:acceptance_precision"), "Precision acceptance");

        for (String id : firstChapter)
        {
            String name = "data/theageofmachinery/quests/" + id.substring(id.indexOf(':') + 1) + ".json";
            require(ReleasePackParity.matches(foundations.resolve(name), combined.resolve(name), name), "Combined draft changed a Foundations quest: " + id);
        }

        for (String id : bothChapters)
        {
            String name = "data/theageofmachinery/quests/" + id.substring(id.indexOf(':') + 1) + ".json";
            require(ReleasePackParity.matches(combined.resolve(name), precision.resolve(name), name), "Third chapter changed an earlier quest: " + id);
        }

        for (String id : threeChapters)
        {
            String name = "data/theageofmachinery/quests/" + id.substring(id.indexOf(':') + 1) + ".json";
            require(ReleasePackParity.matches(precision.resolve(name), factory.resolve(name), name), "Fourth chapter changed an earlier quest: " + id);
        }

        System.out.println("PASS: combined campaigns preserve all thirteen earlier quest definitions and their order.");
    }

    private static void verifyDraft(Path source, Path zip, List<String> expected, String label) throws Exception
    {
        require(CampaignPackValidation.validate(source).manifest().quests().equals(expected), label + " source order mismatch.");

        try (var archive = FileSystems.newFileSystem(zip))
        {
            Path root = archive.getPath("/");
            require(CampaignPackValidation.validate(root).manifest().quests().equals(expected), label + " export order mismatch.");
            var exported = new HashSet<String>();

            try (var paths = Files.walk(root))
            {
                for (Path entry : paths.filter(Files::isRegularFile).toList()) exported.add(root.relativize(entry).toString());
            }

            try (var paths = Files.walk(source))
            {
                for (Path file : paths.filter(Files::isRegularFile).toList())
                {
                    String name = source.relativize(file).toString().replace('\\', '/');
                    require(exported.remove(name) && ReleasePackParity.matches(file, root.resolve(name), name), label + " export is stale: " + name);
                }
            }

            require(exported.isEmpty(), label + " export contains unexpected entries.");
        }

        System.out.println("PASS: " + label + " source and export, " + expected.size() + " ordered quests, runtime parser, snapshot capacity and content parity.");
    }

    private static void reject(ResourceLocation id, String json, String expectedMessage)
    {
        try
        {
            CampaignJsonParser.parseQuest(id, json);
        }
        catch (IllegalArgumentException expected)
        {
            require(expected.getMessage().contains(expectedMessage), "Unexpected diagnostic: " + expected.getMessage());
            return;
        }

        throw new AssertionError("Invalid JSON accepted: " + expectedMessage);
    }

    private static void require(boolean valid, String message)
    {
        if (!valid) throw new AssertionError(message);
    }
}
