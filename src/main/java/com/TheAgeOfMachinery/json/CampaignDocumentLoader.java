package com.TheAgeOfMachinery.json;

import com.TheAgeOfMachinery.reward.QuestRewardDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Shared reading and structural validation for server resources and offline authoring packs. */
public final class CampaignDocumentLoader
{
    private static final ResourceLocation MANIFEST_ID = Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "main"));
    private static final ResourceLocation MANIFEST_FILE = Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "campaigns/main.json"));

    public record Documents(CampaignManifest manifest, Map<String, QuestRewardDefinition> definitions)
    {
        public Documents
        {
            definitions = Map.copyOf(definitions);
        }
    }

    private CampaignDocumentLoader()
    {
    }

    public static Documents read(Function<ResourceLocation, String> readFile)
    {
        Objects.requireNonNull(readFile);
        CampaignManifest manifest;

        try
        {
            manifest = CampaignJsonParser.parseManifest(MANIFEST_ID, readFile.apply(MANIFEST_FILE));
        }
        catch (RuntimeException exception)
        {
            throw failure(MANIFEST_FILE, exception);
        }

        Map<String, QuestRewardDefinition> definitions = new LinkedHashMap<>();
        List<IllegalArgumentException> errors = new ArrayList<>();

        for (String questId : manifest.quests())
        {
            ResourceLocation id = Objects.requireNonNull(ResourceLocation.parse(Objects.requireNonNull(questId)));
            ResourceLocation file = Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath(Objects.requireNonNull(id.getNamespace()), "quests/" + id.getPath() + ".json"));

            try
            {
                if (id.getNamespace().equals(".") || id.getNamespace().equals("..") || Arrays.stream(id.getPath().split("/", -1)).anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals(".."))) throw new IllegalArgumentException("Invalid quest resource path: " + questId);
                definitions.put(questId, CampaignJsonParser.parseQuest(id, readFile.apply(file)));
            }
            catch (RuntimeException exception)
            {
                errors.add(failure(file, exception));
            }
        }

        if (!errors.isEmpty())
        {
            StringBuilder message = new StringBuilder("Campaign rejected: ").append(errors.size()).append(" invalid or missing quest resource(s).");
            for (IllegalArgumentException error : errors) message.append("\n - ").append(error.getMessage());
            IllegalArgumentException result = new IllegalArgumentException(message.toString());
            errors.forEach(result::addSuppressed);
            throw result;
        }

        return new Documents(manifest, definitions);
    }

    private static IllegalArgumentException failure(ResourceLocation file, RuntimeException cause)
    {
        return new IllegalArgumentException("data/" + file.getNamespace() + "/" + file.getPath() + ": " + cause.getMessage(), cause);
    }
}
