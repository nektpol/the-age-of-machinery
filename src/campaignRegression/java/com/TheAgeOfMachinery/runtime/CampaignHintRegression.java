package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;
import com.TheAgeOfMachinery.sync.client.journal.JournalContent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CampaignHintRegression
{
    private static final UUID SESSION = UUID.randomUUID();
    private static final List<String> HINTS = List.of("Nudge", "Guidance secret", "Solution secret");

    public static void main(String[] args)
    {
        var first = new CampaignHintDisclosure();
        var second = new CampaignHintDisclosure();
        var initial = view(first, "test:active", false);
        require(JournalContent.canRevealHint(initial, new JournalContent.Hint("test:active", "main", 1)), "Initial hint not offered.");
        require(!initial.toString().contains("secret"), "Hidden hint in initial view.");
        require(!first.reveal(initial, "test:future", "main", 1), "Future quest request accepted.");
        require(!first.reveal(initial, "test:active", "missing", 1), "Unknown objective accepted.");
        require(!first.reveal(initial, "test:active", "no_hints", 1), "Hint created for legacy objective.");
        require(!first.reveal(initial, "test:active", "main", 3), "Tier skipping accepted.");
        require(first.reveal(initial, "test:active", "main", 1), "First hint rejected.");
        require(first.reveal(initial, "test:active", "main", 1), "Idempotent retry rejected.");
        require(first.count("test:active", "main") == 1, "Duplicate request revealed another hint.");

        var revealed = view(first, "test:active", false);
        require(revealed.playerRevision() == initial.playerRevision() && revealed.rewards().equals(initial.rewards()), "Hint affected progress or rewards.");
        require(!revealed.toString().contains("secret") && revealed.toString().contains("Nudge"), "Wrong hint prefix disclosed.");
        var rows = JournalContent.rows(revealed, JournalContent.Tab.ACTIVE);
        require(rows.contains(new JournalContent.Paragraph("Hint 1: Nudge")), "Revealed hint missing from journal.");
        require(rows.contains(new JournalContent.Hint("test:active", "main", 2)), "Next tier missing.");
        require(!JournalContent.canRevealHint(revealed, new JournalContent.Hint("test:active", "main", 3)), "UI allowed tier skipping.");
        require(!JournalContent.rows(revealed, JournalContent.Tab.HISTORY).toString().contains("Nudge"), "History disclosed an active hint.");
        require(!JournalContent.rows(revealed, JournalContent.Tab.REWARDS).toString().contains("Nudge"), "Rewards disclosed an active hint.");

        require(first.reveal(revealed, "test:active", "main", 2), "Second hint failed.");
        require(first.reveal(view(first, "test:active", false), "test:active", "main", 3), "Third hint failed.");
        var all = view(first, "test:active", false);
        require(all.activeQuest().orElseThrow().objectives().getFirst().revealedHints().equals(HINTS), "All hints were not disclosed.");
        require(JournalContent.rows(all, JournalContent.Tab.ACTIVE).stream().noneMatch(row -> row instanceof JournalContent.Hint), "Fourth hint offered.");
        require(second.count("test:active", "main") == 0, "One player's request changed another player's hints.");
        require(!first.reveal(view(first, "test:active", true), "test:active", "main", 1), "Completed objective accepted hint.");
        require(view(first, "test:next", false).activeQuest().orElseThrow().objectives().getFirst().revealedHints().isEmpty(), "New quest inherited hints.");
        require(new CampaignHintDisclosure().count("test:active", "main") == 0, "New connection inherited previous disclosure.");

        System.out.println("PASS: progressive disclosure, tier skipping, replay, independent player state, inactive/completed/legacy objective rejection and journal controls.");
    }

    private static PlayerCampaignView view(CampaignHintDisclosure disclosure, String questId, boolean complete)
    {
        int count = complete ? 0 : disclosure.count(questId, "main");
        var objective = new PlayerCampaignView.Objective("main", "Main objective", complete ? 1 : 0, 1, false, List.of(), complete ? 0 : 3, HINTS.subList(0, count));
        var legacy = new PlayerCampaignView.Objective("no_hints", "Legacy optional", 0, 1, true, List.of());
        return new PlayerCampaignView(SESSION, 4, true, false, Optional.of(new PlayerCampaignView.ActiveQuest(questId, "Active", "Description", List.of(objective, legacy), complete)), List.of(), List.of());
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
