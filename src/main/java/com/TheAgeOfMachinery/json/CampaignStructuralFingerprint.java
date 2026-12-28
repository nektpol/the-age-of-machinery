package com.TheAgeOfMachinery.json;

import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.quest.ObjectiveTrigger;
import com.TheAgeOfMachinery.quest.QuestIngredient;
import com.TheAgeOfMachinery.quest.QuestObjective;
import com.TheAgeOfMachinery.reward.ExperienceReward;
import com.TheAgeOfMachinery.reward.ItemReward;
import com.TheAgeOfMachinery.reward.QuestRewardDefinition;
import com.TheAgeOfMachinery.reward.RewardDefinition;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/** Canonical version-1 structural digest. Presentation text is deliberately excluded. */
public final class CampaignStructuralFingerprint
{
    private CampaignStructuralFingerprint()
    {
    }

    public static List<String> prefixes(CampaignDefinition campaign)
    {
        Objects.requireNonNull(campaign);
        return IntStream.rangeClosed(1, campaign.questCount())
                .mapToObj(count -> of(new CampaignDefinition(campaign.quests().subList(0, count)))).toList();
    }

    public static String of(CampaignDefinition campaign)
    {
        Objects.requireNonNull(campaign);

        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            try (DataOutputStream out = new DataOutputStream(new DigestOutputStream(OutputStream.nullOutputStream(), digest)))
            {
                text(out, "TAM-CAMPAIGN-STRUCTURE-1");
                out.writeInt(campaign.quests().size());

                for (QuestRewardDefinition definition : campaign.quests())
                {
                    text(out, definition.quest().id());
                    out.writeInt(definition.quest().objectives().size());

                    for (QuestObjective objective : definition.quest().objectives())
                    {
                        text(out, objective.id());
                        out.writeInt(objective.requiredAmount());
                        out.writeBoolean(objective.optional());
                        ObjectiveTrigger trigger = objective.trigger();
                        text(out, trigger.type().name());
                        text(out, trigger.itemId());
                        text(out, trigger.machineId());
                        out.writeFloat(trigger.minSpeed());
                        out.writeInt(objective.ingredients().size());

                        for (QuestIngredient ingredient : objective.ingredients())
                        {
                            text(out, ingredient.resourceId());
                            out.writeBoolean(ingredient.tag());
                            out.writeInt(ingredient.amount());
                        }

                        out.writeInt(objective.hints().size());
                    }

                    rewards(out, definition.mainRewards());
                    List<String> optionalKeys = definition.optionalRewards().keySet().stream().sorted().toList();
                    out.writeInt(optionalKeys.size());

                    for (String key : optionalKeys)
                    {
                        text(out, key);
                        rewards(out, definition.optionalRewards().get(key));
                    }
                }
            }

            return HexFormat.of().formatHex(digest.digest());
        }
        catch (NoSuchAlgorithmException exception)
        {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    private static void rewards(DataOutputStream out, List<RewardDefinition> rewards) throws IOException
    {
        out.writeInt(rewards.size());

        for (RewardDefinition reward : rewards)
        {
            text(out, reward.id());
            out.writeInt(reward.amount());

            if (reward instanceof ExperienceReward) text(out, "EXPERIENCE");
            else if (reward instanceof ItemReward item)
            {
                text(out, "ITEM");
                text(out, item.itemId());
            }
            else throw new IllegalArgumentException("Unsupported reward definition.");
        }
    }

    private static void text(DataOutputStream out, String value) throws IOException
    {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }
}
