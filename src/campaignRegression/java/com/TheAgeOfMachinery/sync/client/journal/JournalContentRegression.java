package com.TheAgeOfMachinery.sync.client.journal;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class JournalContentRegression
{
    public static void main(String[] arguments)
    {
        UUID session = UUID.randomUUID();
        var ingredient = new PlayerCampaignView.Ingredient("minecraft:planks", true, 4);
        var objective = new PlayerCampaignView.Objective("craft", "Craft a table", 0, 1, false, List.of(ingredient));
        var optional = new PlayerCampaignView.Objective("bonus", "Craft a furnace", 0, 1, true, List.of(new PlayerCampaignView.Ingredient("minecraft:cobblestone", false, 8)));
        var active = new PlayerCampaignView.ActiveQuest("test:current", "Current workshop", "Prepare the workshop", List.of(objective, optional), false);
        var old = new PlayerCampaignView.CompletedQuest("test:old", "Old workshop", "Already completed", List.of(new PlayerCampaignView.Objective("main", "Gather stone", 16, 16, false, List.of())));
        var newer = new PlayerCampaignView.CompletedQuest("test:newer", "Recent workshop", "Completed recently", List.of(new PlayerCampaignView.Objective("main", "Gather wood", 8, 8, false, List.of())));
        var claimed = new PlayerCampaignView.Reward("main_xp", PlayerCampaignView.RewardKind.EXPERIENCE, 25, Optional.empty(), true);
        var available = new PlayerCampaignView.Reward("main_xp", PlayerCampaignView.RewardKind.EXPERIENCE, 50, Optional.empty(), false);
        var item = new PlayerCampaignView.Reward("iron", PlayerCampaignView.RewardKind.ITEM, 2, Optional.of("minecraft:iron_ingot"), false);
        var view = new PlayerCampaignView(session, 5, true, false, Optional.of(active), List.of(old, newer), List.of(new PlayerCampaignView.RewardGroup(old.id(), old.title(), List.of(claimed)), new PlayerCampaignView.RewardGroup(newer.id(), newer.title(), List.of(available, item))));

        var activeRows = JournalContent.rows(view, JournalContent.Tab.ACTIVE);
        require(activeRows.getFirst().equals(new JournalContent.Heading(active.title())), "Current quest not displayed.");
        require(activeRows.contains(new JournalContent.Objective(objective)) && activeRows.contains(new JournalContent.Objective(optional)), "Objective details were lost.");
        require(activeRows.contains(new JournalContent.Ingredient(ingredient)), "Authored ingredient tag/quantity was lost.");
        require(activeRows.stream().noneMatch(row -> row instanceof JournalContent.Reward), "Active journal exposed rewards.");
        require(!JournalContent.canAdvance(view, active.id()), "Incomplete quest enabled advancement.");
        require(!JournalContent.canAdvance(view, old.id()), "Completed quest enabled advancement.");
        require(!JournalContent.canAdvance(view, "test:future"), "Future quest enabled advancement.");
        require(!JournalContent.canClaim(view, active.id(), "main_xp"), "Unearned reward enabled claiming.");
        require(!JournalContent.canClaim(view, old.id(), "main_xp"), "Claimed reward remained actionable.");
        require(JournalContent.canClaim(view, newer.id(), "main_xp") && JournalContent.canClaim(view, newer.id(), "iron"), "Earned rewards were not independently actionable.");
        require(!JournalContent.canClaim(view, newer.id(), "missing"), "Unknown reward enabled claiming.");

        var rewards = JournalContent.rows(view, JournalContent.Tab.REWARDS);
        require(rewards.contains(new JournalContent.Reward(old.id(), claimed)), "Claimed reward history was lost.");
        require(rewards.contains(new JournalContent.Reward(newer.id(), available)) && rewards.contains(new JournalContent.Reward(newer.id(), item)), "Earned reward values or quest association were lost.");
        require(rewards.stream().filter(row -> row instanceof JournalContent.Reward).count() == 3, "Journal invented or dropped rewards.");
        require(!rewards.contains(new JournalContent.Heading(active.title())), "Active quest leaked into earned rewards.");

        var history = JournalContent.rows(view, JournalContent.Tab.HISTORY);
        require(history.getFirst().equals(new JournalContent.Heading(newer.title())), "Completed history order incorrect.");
        require(history.contains(new JournalContent.Heading(old.title())), "Old history disappeared.");
        require(!history.contains(new JournalContent.Heading(active.title())), "Current quest leaked into history.");

        var readyQuest = new PlayerCampaignView.ActiveQuest(active.id(), active.title(), active.description(), List.of(new PlayerCampaignView.Objective(objective.id(), objective.description(), 1, 1, false, objective.ingredients()), optional), true);
        var ready = new PlayerCampaignView(session, 6, true, false, Optional.of(readyQuest), view.history(), view.rewards());
        require(JournalContent.canAdvance(ready, active.id()), "Optional incomplete objective prevented valid advance.");
        require(activeRows.contains(new JournalContent.Objective(objective)) && !activeRows.contains(new JournalContent.Objective(readyQuest.objectives().getFirst())), "Earlier rows changed after a new snapshot.");
        require(JournalContent.rows(ready, JournalContent.Tab.ACTIVE).contains(new JournalContent.Objective(readyQuest.objectives().getFirst())), "Live objective count was not projected.");
        require(!JournalContent.canAdvance(ready, "test:previous"), "Stale quest ID was accepted.");

        var complete = new PlayerCampaignView(session, 7, true, true, Optional.empty(), view.history(), view.rewards());
        require(JournalContent.rows(complete, JournalContent.Tab.ACTIVE).getFirst().equals(new JournalContent.Heading("Campaign completed")), "Completion state missing.");
        require(!JournalContent.canAdvance(complete, active.id()) && JournalContent.canClaim(complete, newer.id(), "iron"), "Completed campaign did not preserve earned rewards.");
        var uninitialized = new PlayerCampaignView(UUID.randomUUID(), 0, false, false, Optional.empty(), List.of(), List.of());
        require(!JournalContent.canAdvance(uninitialized, active.id()) && !JournalContent.canClaim(uninitialized, newer.id(), "iron"), "New connection inherited previous action availability.");
        require(JournalContent.rows(uninitialized, JournalContent.Tab.REWARDS).stream().noneMatch(row -> row instanceof JournalContent.Reward), "New connection retained old rewards.");

        try
        {
            activeRows.clear();
            throw new AssertionError("Journal rows were mutable.");
        }
        catch (UnsupportedOperationException expected)
        {
        }

        System.out.println("PASS: authorized journal tabs, immutable progress/ingredient quantities, earned/claimed reward isolation, active quest action gates and empty/completed state.");
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
