package com.TheAgeOfMachinery.persistence;

import com.TheAgeOfMachinery.quest.CampaignDefinition;
import com.TheAgeOfMachinery.quest.PlayerQuestProgress;
import com.TheAgeOfMachinery.quest.QuestObjective;
import com.TheAgeOfMachinery.quest.QuestProgress;
import com.TheAgeOfMachinery.quest.QuestState;
import com.TheAgeOfMachinery.reward.PlayerRewardInventory;
import com.TheAgeOfMachinery.reward.QuestRewardDefinition;
import com.TheAgeOfMachinery.reward.RewardDefinition;
import com.TheAgeOfMachinery.reward.RewardEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Check the loaded history and entitlements against the current ordered campaign. */
public final class CampaignProgressCompatibility
{
    private CampaignProgressCompatibility()
    {
    }

    public static void validate(UUID playerId, PlayerQuestProgress quests, PlayerRewardInventory rewards, CampaignDefinition campaign)
    {
        Map<String, QuestProgress> history = quests == null ? Map.of() : quests.getQuestProgressSnapshot();
        Map<String, List<RewardEntry>> groups = rewards == null ? Map.of() : rewards.getRewardGroupsSnapshot();
        if (history.isEmpty() && groups.isEmpty()) return;
        if (quests == null || !playerId.equals(quests.getPlayerId()) || (rewards != null && !playerId.equals(rewards.getPlayerId()))) fail(playerId, "Mismatched saved player identity.");
        Set<String> visited = new HashSet<>();
        Set<String> completed = new HashSet<>();
        boolean reachedGap = false;
        boolean reachedActive = false;

        for (QuestRewardDefinition definition : campaign.quests())
        {
            String id = definition.quest().id();
            QuestProgress progress = history.get(id);

            if (progress == null)
            {
                reachedGap = true;
                continue;
            }

            if (reachedGap || reachedActive) fail(playerId, "Saved quest is outside the contiguous campaign prefix: " + id);
            visited.add(id);
            Map<String, QuestObjective> objectives = new HashMap<>();
            for (QuestObjective objective : definition.quest().objectives()) objectives.put(objective.id(), objective);

            for (var entry : progress.getObjectiveProgressSnapshot().entrySet())
            {
                QuestObjective objective = objectives.get(entry.getKey());
                if (objective == null || entry.getValue() < 0 || entry.getValue() > objective.requiredAmount()) fail(playerId, "Invalid saved objective progress: " + id + "/" + entry.getKey());
            }

            if (progress.getState() == QuestState.ACTIVE)
            {
                reachedActive = true;
                if (groups.containsKey(id)) fail(playerId, "Unfinished quest has unlocked rewards: " + id);
                continue;
            }

            if (progress.getState() != QuestState.COMPLETED) fail(playerId, "Unexpected saved quest state: " + id);
            completed.add(id);
            List<RewardDefinition> expected = new ArrayList<>(definition.mainRewards());

            for (QuestObjective objective : definition.quest().objectives())
            {
                if (!objective.optional() && !progress.isObjectiveComplete(objective)) fail(playerId, "Completed quest has an unfinished mandatory objective: " + id + "/" + objective.id());
                if (objective.optional() && progress.isObjectiveComplete(objective)) expected.addAll(definition.optionalRewards().getOrDefault(objective.id(), List.of()));
            }

            List<RewardEntry> actual = groups.get(id);
            if (actual == null || !actual.stream().map(RewardEntry::reward).toList().equals(expected)) fail(playerId, "Earned reward values or eligibility differ for quest: " + id);
        }

        if (!visited.equals(history.keySet())) fail(playerId, "Saved history contains missing or unknown quest IDs.");
        if (!completed.equals(groups.keySet())) fail(playerId, "Reward groups do not match completed quests.");
        if (!reachedActive && completed.size() != campaign.questCount()) fail(playerId, "Incomplete campaign has no active quest.");
    }

    private static void fail(UUID playerId, String message)
    {
        throw new IllegalStateException("Campaign save incompatible for " + playerId + ": " + message + " Restore a matching datapack/world backup; no progress was rewritten.");
    }
}
