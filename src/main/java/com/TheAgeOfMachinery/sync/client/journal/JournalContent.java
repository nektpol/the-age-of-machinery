package com.TheAgeOfMachinery.sync.client.journal;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Presentation only. This class can consume authorized snapshots, never campaign definitions or save data.
public final class JournalContent
{
    public enum Tab
    {
        ACTIVE,
        HISTORY,
        REWARDS
    }

    public sealed interface Row permits Heading, Paragraph, Objective, Ingredient, Reward, Hint
    {
    }

    public record Heading(String text) implements Row
    {
    }

    public record Paragraph(String text) implements Row
    {
    }

    public record Objective(PlayerCampaignView.Objective objective) implements Row
    {
    }

    public record Ingredient(PlayerCampaignView.Ingredient ingredient) implements Row
    {
    }

    public record Reward(String questId, PlayerCampaignView.Reward reward) implements Row
    {
    }

    public record Hint(String questId, String objectiveId, int level) implements Row
    {
    }

    private JournalContent()
    {
    }

    public static List<Row> rows(PlayerCampaignView view, Tab tab)
    {
        Objects.requireNonNull(view);
        Objects.requireNonNull(tab);
        List<Row> rows = new ArrayList<>();

        switch (tab)
        {
            case ACTIVE -> active(view, rows);
            case HISTORY -> history(view, rows);
            case REWARDS -> rewards(view, rows);
        }

        return List.copyOf(rows);
    }

    private static void active(PlayerCampaignView view, List<Row> rows)
    {
        if (view.activeQuest().isEmpty())
        {
            if (view.campaignComplete()) rows.add(new Heading("Campaign completed"));
            else if (!view.initialized()) rows.add(new Paragraph("Your campaign has not been initialized yet."));
            else rows.add(new Paragraph("No active quest."));
            return;
        }

        var quest = view.activeQuest().get();
        rows.add(new Heading(quest.title()));
        rows.add(new Paragraph(quest.description()));
        rows.add(new Heading("Objectives"));

        for (var objective : quest.objectives())
        {
            rows.add(new Objective(objective));

            for (var ingredient : objective.ingredients())
            {
                rows.add(new Ingredient(ingredient));
            }

            for (int i = 0; i < objective.revealedHints().size(); i++)
            {
                rows.add(new Paragraph("Hint " + (i + 1) + ": " + objective.revealedHints().get(i)));
            }

            if (objective.revealedHints().size() < objective.hintCount()) rows.add(new Hint(quest.id(), objective.id(), objective.revealedHints().size() + 1));
        }

        if (quest.canAdvance()) rows.add(new Paragraph("Mandatory objectives completed. Advance when you are ready; unfinished optional objectives will not earn their rewards."));
    }

    private static void history(PlayerCampaignView view, List<Row> rows)
    {
        if (view.history().isEmpty())
        {
            rows.add(new Paragraph("No completed quests yet."));
            return;
        }

        for (int i = view.history().size() - 1; i >= 0; i--)
        {
            var quest = view.history().get(i);
            rows.add(new Heading(quest.title()));
            rows.add(new Paragraph(quest.description()));

            for (var objective : quest.objectives())
            {
                rows.add(new Objective(objective));
            }
        }
    }

    private static void rewards(PlayerCampaignView view, List<Row> rows)
    {
        if (view.rewards().isEmpty())
        {
            rows.add(new Paragraph("No earned rewards yet."));
            return;
        }

        for (int i = view.rewards().size() - 1; i >= 0; i--)
        {
            var group = view.rewards().get(i);
            rows.add(new Heading(group.questTitle()));

            for (var reward : group.entries())
            {
                rows.add(new Reward(group.questId(), reward));
            }
        }
    }

    public static boolean canAdvance(PlayerCampaignView view, String questId)
    {
        return view.activeQuest().filter(quest -> quest.id().equals(questId) && quest.canAdvance()).isPresent();
    }

    public static boolean canRevealHint(PlayerCampaignView view, Hint hint)
    {
        return view.activeQuest().filter(quest -> quest.id().equals(hint.questId())).stream().flatMap(quest -> quest.objectives().stream()).anyMatch(objective -> objective.id().equals(hint.objectiveId()) && !objective.complete() && hint.level() == objective.revealedHints().size() + 1 && hint.level() <= objective.hintCount());
    }

    public static boolean canClaim(PlayerCampaignView view, String questId, String rewardId)
    {
        for (var group : view.rewards())
        {
            if (!group.questId().equals(questId)) continue;

            for (var reward : group.entries())
            {
                if (reward.id().equals(rewardId)) return !reward.claimed();
            }
        }

        return false;
    }
}
