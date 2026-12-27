package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.HashMap;
import java.util.Map;

// One instance per connected player. Only the currently active quest has disclosure state.
final class CampaignHintDisclosure
{
    private String questId;
    private final Map<String, Integer> revealed = new HashMap<>();

    int count(String questId, String objectiveId)
    {
        return questId.equals(this.questId) ? revealed.getOrDefault(objectiveId, 0) : 0;
    }

    boolean reveal(PlayerCampaignView view, String questId, String objectiveId, int level)
    {
        var active = view.activeQuest().orElse(null);
        if (active == null || !active.id().equals(questId)) return false;

        for (var objective : active.objectives())
        {
            if (!objective.id().equals(objectiveId)) continue;
            if (objective.complete() || level < 1 || level > objective.hintCount()) return false;
            int current = count(questId, objectiveId);
            if (level <= current) return true; // Idempotent retry; never reveals another tier.
            if (level != current + 1) return false;

            if (!questId.equals(this.questId))
            {
                this.questId = questId;
                revealed.clear();
            }

            revealed.put(objectiveId, level);
            return true;
        }

        return false;
    }
}
