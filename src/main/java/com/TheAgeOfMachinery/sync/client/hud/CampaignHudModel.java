package com.TheAgeOfMachinery.sync.client.hud;

import com.TheAgeOfMachinery.quest.ObjectiveProgressChange;
import com.TheAgeOfMachinery.runtime.CampaignProgressFeedback;
import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// HUD presentation is derived exclusively from an authorized client view.
public final class CampaignHudModel
{
    public record Objective(String description, int current, int required, boolean optional)
    {
    }

    public record Tracker(String title, int completedMandatory, int totalMandatory, boolean ready, boolean campaignComplete, List<Objective> objectives, int remainingObjectives, long unclaimedRewards)
    {
        public Tracker
        {
            objectives = List.copyOf(objectives);
        }
    }

    public record Notice(String title, String detail)
    {
    }

    private CampaignHudModel()
    {
    }

    public static Optional<Tracker> tracker(PlayerCampaignView view, int maxRows)
    {
        Objects.requireNonNull(view);
        if (maxRows < 0) throw new IllegalArgumentException("Invalid HUD row limit.");
        if (!view.initialized()) return Optional.empty();

        long unclaimed = view.rewards().stream().flatMap(group -> group.entries().stream()).filter(reward -> !reward.claimed()).count();
        var active = view.activeQuest().orElse(null);
        if (active == null)
        {
            if (!view.campaignComplete() || unclaimed == 0) return Optional.empty();
            return Optional.of(new Tracker("Campaign completed", 0, 0, false, true, List.of(), 0, unclaimed));
        }

        List<Objective> rows = new ArrayList<>();
        int mandatory = 0;
        int completed = 0;
        int unfinished = 0;

        for (var objective : active.objectives())
        {
            if (!objective.optional())
            {
                mandatory++;
                if (objective.complete()) completed++;
            }

            if (!objective.complete()) unfinished++;
            if (!objective.optional() && !objective.complete() && rows.size() < maxRows) rows.add(row(objective));
        }

        for (var objective : active.objectives())
        {
            if (objective.optional() && !objective.complete() && rows.size() < maxRows) rows.add(row(objective));
        }

        return Optional.of(new Tracker(active.title(), completed, mandatory, active.canAdvance(), false, rows, unfinished - rows.size(), unclaimed));
    }

    private static Objective row(PlayerCampaignView.Objective objective)
    {
        return new Objective(objective.description(), objective.currentAmount(), objective.requiredAmount(), objective.optional());
    }

    // Only observed, committed transitions are announced. A batched update produces at most one notice.
    public static Optional<Notice> transition(PlayerCampaignView previous, PlayerCampaignView current)
    {
        Objects.requireNonNull(current);
        if (previous == null || !previous.initialized() || !current.initialized()) return Optional.empty();
        if (!previous.sessionId().equals(current.sessionId()) || current.playerRevision() <= previous.playerRevision()) return Optional.empty();

        if (!previous.campaignComplete() && current.campaignComplete()) return Optional.of(new Notice("Campaign completed", "Your earned rewards are in the Journal."));

        var before = previous.activeQuest().orElse(null);
        var after = current.activeQuest().orElse(null);

        if (after != null && (before == null || !before.id().equals(after.id()))) return Optional.of(new Notice("New quest", after.title()));

        if (before != null && after != null)
        {
            List<ObjectiveProgressChange> completed = new ArrayList<>();

            for (var objective : after.objectives())
            {
                if (!objective.complete()) continue;

                for (var old : before.objectives())
                {
                    if (!old.id().equals(objective.id()) || old.requiredAmount() != objective.requiredAmount() || old.complete()) continue;
                    var change = new ObjectiveProgressChange(after.id(), objective.id(), objective.description(), objective.optional(), old.currentAmount(), objective.currentAmount(), objective.requiredAmount());
                    if (change.completedNow()) completed.add(change);
                    break;
                }
            }

            if (!before.canAdvance() && after.canAdvance())
            {
                String detail = completed.size() == 1 ? CampaignProgressFeedback.completionMessage(completed.getFirst()).orElseThrow() : "All mandatory objectives complete.";
                return Optional.of(new Notice("Quest ready to advance", detail));
            }

            if (completed.size() == 1)
            {
                var change = completed.getFirst();
                return Optional.of(new Notice(CampaignProgressFeedback.completionLabel(change.optional()), change.description()));
            }

            if (completed.size() > 1) return Optional.of(new Notice("Objectives completed", completed.size() + " objectives completed."));
        }

        int claimed = newlyClaimed(previous, current);
        if (claimed > 0) return Optional.of(new Notice("Reward claimed", claimed == 1 ? "Your reward has been delivered." : claimed + " rewards delivered."));

        return Optional.empty();
    }

    private static int newlyClaimed(PlayerCampaignView previous, PlayerCampaignView current)
    {
        if (previous.rewards().equals(current.rewards())) return 0;
        Map<String, Set<String>> unclaimed = new HashMap<>();

        for (var group : previous.rewards())
        {
            Set<String> ids = new HashSet<>();

            for (var reward : group.entries())
            {
                if (!reward.claimed()) ids.add(reward.id());
            }

            unclaimed.put(group.questId(), ids);
        }

        int count = 0;

        for (var group : current.rewards())
        {
            Set<String> ids = unclaimed.get(group.questId());
            if (ids == null || ids.isEmpty()) continue;

            for (var reward : group.entries())
            {
                if (reward.claimed() && ids.contains(reward.id())) count++;
            }
        }

        return count;
    }
}
