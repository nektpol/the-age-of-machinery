package com.TheAgeOfMachinery.json;

import net.minecraft.resources.ResourceLocation;

import java.nio.file.Files;
import java.nio.file.Path;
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

        System.out.println("PASS: strict JSON, duplicate keys, trailing content, invalid quantities and aggregated resource diagnostics.");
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
