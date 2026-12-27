package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.reward.ItemReward;
import com.TheAgeOfMachinery.reward.RewardDefinition;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Conservative preflight using the actual view codec. Every possible earned
 * reward and historical objective fits, including the largest active hint delta.
 */
public final class CampaignCapacity
{
    private static final UUID PROBE_ID = new UUID(0, 0);

    private CampaignCapacity()
    {
    }

    public static void requireFits(CampaignDefinition campaign)
    {
        List<PlayerCampaignView.CompletedQuest> history = new ArrayList<>();
        List<PlayerCampaignView.RewardGroup> groups = new ArrayList<>();
        int maxActiveDelta = 0;

        try
        {
            for (var definition : campaign.quests())
            {
                var quest = definition.quest();
                List<PlayerCampaignView.Objective> completedObjectives = quest.objectives().stream().map(objective -> new PlayerCampaignView.Objective(objective.id(), objective.description(), objective.requiredAmount(), objective.requiredAmount(), objective.optional(), objective.ingredients().stream().map(i -> new PlayerCampaignView.Ingredient(i.resourceId(), i.tag(), i.amount())).toList())).toList();
                List<PlayerCampaignView.Objective> activeObjectives = quest.objectives().stream().map(objective -> new PlayerCampaignView.Objective(objective.id(), objective.description(), objective.hints().isEmpty() ? objective.requiredAmount() : objective.requiredAmount() - 1, objective.requiredAmount(), objective.optional(), objective.ingredients().stream().map(i -> new PlayerCampaignView.Ingredient(i.resourceId(), i.tag(), i.amount())).toList(), objective.hints().size(), objective.hints())).toList();

                var completed = new PlayerCampaignView.CompletedQuest(quest.id(), quest.title(), quest.description(), completedObjectives);
                var active = new PlayerCampaignView.ActiveQuest(quest.id(), quest.title(), quest.description(), activeObjectives, false);
                history.add(completed);
                int activeBytes = encodedSize(new PlayerCampaignView(PROBE_ID, Long.MAX_VALUE, true, false, Optional.of(active), List.of(), List.of()));
                int completedBytes = encodedSize(new PlayerCampaignView(PROBE_ID, Long.MAX_VALUE, true, true, Optional.empty(), List.of(completed), List.of()));
                maxActiveDelta = Math.max(maxActiveDelta, activeBytes - completedBytes);

                List<RewardDefinition> earned = new ArrayList<>(definition.mainRewards());
                for (var objective : quest.objectives())
                {
                    if (objective.optional()) earned.addAll(definition.optionalRewards().getOrDefault(objective.id(), List.of()));
                }

                if (!earned.isEmpty())
                {
                    List<PlayerCampaignView.Reward> rewards = earned.stream().map(CampaignCapacity::reward).toList();
                    groups.add(new PlayerCampaignView.RewardGroup(quest.id(), quest.title(), rewards));
                }
            }

            // The final view has all history/rewards and maximum revision size;
            // replacing one historical entry by its active form adds at most this delta.
            int fullHistory = encodedSize(new PlayerCampaignView(PROBE_ID, Long.MAX_VALUE, true, true, Optional.empty(), history, groups));
            if ((long) fullHistory + maxActiveDelta > CampaignViewCodec.MAX_BYTES) throw new IllegalArgumentException("Fully earned history plus active hints exceeds the network byte budget.");
        }
        catch (RuntimeException exception)
        {
            throw new IllegalArgumentException("Campaign exceeds the supported Journal snapshot capacity (512 KiB, bounded fields/lists). Reduce campaign content or implement paginated delivery before activation: " + exception.getMessage(), exception);
        }
    }

    private static PlayerCampaignView.Reward reward(RewardDefinition definition)
    {
        if (definition instanceof ItemReward item) return new PlayerCampaignView.Reward(item.id(), PlayerCampaignView.RewardKind.ITEM, item.amount(), Optional.of(item.itemId()), false);
        return new PlayerCampaignView.Reward(definition.id(), PlayerCampaignView.RewardKind.EXPERIENCE, definition.amount(), Optional.empty(), false);
    }

    private static int encodedSize(PlayerCampaignView view)
    {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

        try
        {
            CampaignViewCodec.CODEC.encode(buffer, view);
            return buffer.readableBytes();
        }
        finally
        {
            buffer.release();
        }
    }
}
