package com.TheAgeOfMachinery.json;

import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.quest.QuestIngredient;
import com.TheAgeOfMachinery.quest.QuestObjective;
import com.TheAgeOfMachinery.reward.QuestRewardDefinition;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringWriter;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads the currently active server data packs at server startup.
 * Also used to prepare a candidate during compatible live reload.
 */
public final class CampaignDataPackLoader
{
    private CampaignDataPackLoader()
    {
    }

    public static CampaignDefinition load(ResourceManager resourceManager)
    {
        Objects.requireNonNull(resourceManager, "Server resource manager cannot be null.");

        CampaignDocumentLoader.Documents documents = CampaignDocumentLoader.read(file -> readJson(resourceManager, file));
        CampaignDefinition candidate = CampaignDefinitionAssembler.assemble(documents.manifest(), documents.definitions());
        validateIngredientTags(candidate);
        return candidate;
    }

    private static String readJson(ResourceManager resourceManager, ResourceLocation fileId)
    {
        try (BufferedReader reader = resourceManager.openAsReader(Objects.requireNonNull(fileId, "File ID cannot be null.")))
        {
            StringWriter contents = new StringWriter();
            reader.transferTo(contents);
            return contents.toString();
        }
        catch (IOException exception)
        {
            throw new IllegalStateException("Missing or unreadable campaign data-pack resource: data/" + fileId.getNamespace() + "/" + fileId.getPath(), exception);
        }
    }

    private static void validateIngredientTags(CampaignDefinition campaign)
    {
        for (QuestRewardDefinition definition : campaign.quests())
        {
            for (QuestObjective objective : definition.quest().objectives())
            {
                for (QuestIngredient ingredient : objective.ingredients())
                {
                    if (!ingredient.tag()) continue;

                    ResourceLocation tagId = Objects.requireNonNull(ResourceLocation.parse(Objects.requireNonNull(ingredient.resourceId())));
                    TagKey<Item> tagKey = TagKey.create(Objects.requireNonNull(Registries.ITEM, "Item registry cannot be null."), tagId);
                    Optional<HolderSet.Named<Item>> tag = BuiltInRegistries.ITEM.getTag(Objects.requireNonNull(tagKey, "Tag key cannot be null."));

                    if (tag.isEmpty() || tag.get().size() == 0)
                    {
                        throw new IllegalArgumentException("[" + definition.quest().id() + "] objectives." + objective.id() + ": Unknown or empty item ingredient tag: #" + ingredient.resourceId());
                    }
                }
            }
        }
    }
}
