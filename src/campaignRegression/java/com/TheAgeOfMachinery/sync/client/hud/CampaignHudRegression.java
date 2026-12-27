package com.TheAgeOfMachinery.sync.client.hud;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CampaignHudRegression
{
    private static final UUID SESSION = UUID.randomUUID();

    public static void main(String[] args)
    {
        verifyCompactLayout();
        verifyScaledAndMinimizedLayout();
        var before = active(1, 0, 0, 0, false);
        var tracker = CampaignHudModel.tracker(before, 2).orElseThrow();
        require(tracker.objectives().size() == 2 && tracker.remainingObjectives() == 1, "Tracker row limit failed.");
        require(!tracker.objectives().getFirst().optional() && !tracker.objectives().getLast().optional(), "Optional tasks displaced mandatory tasks.");
        require(tracker.totalMandatory() == 2 && tracker.completedMandatory() == 0 && !tracker.ready(), "Invalid tracker summary.");
        require(!tracker.toString().contains("PRIVATE_HINT"), "HUD exposed hint text instead of objective state.");
        require(CampaignHudModel.tracker(before, 0).orElseThrow().remainingObjectives() == 3, "Small-screen tracker omitted remaining count.");

        var partial = active(2, 1, 0, 0, false);
        var firstComplete = active(3, 2, 0, 0, false);
        var optionalComplete = active(4, 2, 0, 1, false);
        var ready = active(5, 2, 1, 1, true);
        require(CampaignHudModel.transition(null, ready).isEmpty(), "Join replayed existing completion.");
        require(CampaignHudModel.transition(before, partial).isEmpty(), "Partial progress generated a notification.");
        require(CampaignHudModel.transition(partial, firstComplete).orElseThrow().title().equals("Quest objective completed"), "Mandatory completion not announced.");
        require(CampaignHudModel.transition(firstComplete, optionalComplete).orElseThrow().title().equals("Optional objective completed"), "Optional completion not announced.");
        require(CampaignHudModel.transition(optionalComplete, ready).orElseThrow().title().equals("Quest ready to advance"), "Ready transition not announced.");
        require(CampaignHudModel.transition(before, active(2, 2, 0, 1, false)).orElseThrow().title().equals("Objectives completed"), "Batch did not collapse to one notice.");
        require(CampaignHudModel.transition(ready, active(5, 2, 1, 1, true)).isEmpty(), "Same-revision refresh replayed completion.");
        require(CampaignHudModel.transition(ready, active(6, 2, 1, 1, true)).isEmpty(), "Unrelated revision replayed completion.");
        require(CampaignHudModel.transition(ready, before).isEmpty(), "Old revision generated notification.");
        var readyTracker = CampaignHudModel.tracker(ready, 3).orElseThrow();
        require(readyTracker.ready() && readyTracker.objectives().isEmpty(), "Completed objectives stayed in active tracker.");

        var next = new PlayerCampaignView(SESSION, 6, true, false, Optional.of(new PlayerCampaignView.ActiveQuest("test:next", "Next quest", "Next description", List.of(new PlayerCampaignView.Objective("next", "Next objective", 0, 1, false, List.of())), false)), List.of(history()), List.of(rewards(false)));
        require(CampaignHudModel.transition(ready, next).orElseThrow().title().equals("New quest"), "Advancement not announced.");
        require(CampaignHudModel.tracker(next, 3).orElseThrow().unclaimedRewards() == 1, "Earned reward count missing.");

        var claimed = new PlayerCampaignView(SESSION, 7, true, false, next.activeQuest(), next.history(), List.of(rewards(true)));
        require(CampaignHudModel.transition(next, claimed).orElseThrow().title().equals("Reward claimed"), "Committed reward claim not announced.");
        require(CampaignHudModel.transition(claimed, claimed).isEmpty(), "Claim replayed.");

        var complete = new PlayerCampaignView(SESSION, 8, true, true, Optional.empty(), List.of(history()), List.of(rewards(true)));
        require(CampaignHudModel.transition(claimed, complete).orElseThrow().title().equals("Campaign completed"), "Final completion not announced.");
        require(CampaignHudModel.tracker(complete, 3).isEmpty(), "Finished campaign without unclaimed rewards cluttered HUD.");
        var unclaimed = new PlayerCampaignView(SESSION, 8, true, true, Optional.empty(), List.of(history()), List.of(rewards(false)));
        require(CampaignHudModel.tracker(unclaimed, 3).orElseThrow().campaignComplete(), "Final earned reward reminder missing.");
        var newSession = new PlayerCampaignView(UUID.randomUUID(), 8, true, true, Optional.empty(), List.of(history()), List.of(rewards(false)));
        require(CampaignHudModel.transition(claimed, newSession).isEmpty(), "New session replayed old campaign milestones.");

        var feedback = new CampaignHudFeedback();
        feedback.accept(null, firstComplete, 0);
        require(feedback.visible(0).isEmpty(), "Initial snapshot generated a notice.");
        feedback.accept(partial, firstComplete, 1);
        require(feedback.visible(1).isPresent(), "Observed completion notice missing.");
        feedback.accept(firstComplete, active(3, 2, 0, 0, false), 3_000_000_000L);
        require(feedback.visible(5_000_000_001L).isEmpty(), "Cosmetic refresh extended notice life.");
        feedback.accept(optionalComplete, ready, 6_000_000_000L);
        require(feedback.visible(12_000_000_000L).isPresent(), "Notice expired before the first eligible HUD frame.");
        require(feedback.visible(17_000_000_000L).isEmpty(), "Shown notice exceeded its five-second window.");
        feedback.accept(partial, firstComplete, 18_000_000_000L);
        require(feedback.visible(48_000_000_000L).isEmpty(), "Old hidden notice replayed after its maximum age.");
        feedback.accept(optionalComplete, ready, 49_000_000_000L);
        feedback.clear();
        require(feedback.visible(49_000_000_001L).isEmpty(), "Disconnect retained notice.");

        System.out.println("PASS: authorized HUD objective priority, bounded tracker, earned reward reminders, committed snapshot milestones, batching, no partial/reconnect/reload replay, transient notice expiration, compact right-centered layout, pixel-aligned scaling and minimized book placement.");
    }

    private static void verifyCompactLayout()
    {
        int screenWidth = 683;
        int screenHeight = 273;
        int width = CampaignHudLayout.width(screenWidth, 1);
        int height = CampaignHudLayout.trackerHeight(2, false, false);
        int x = CampaignHudLayout.x(screenWidth, width, 8, true);
        int y = CampaignHudLayout.y(screenHeight, height, true, 24);

        require(width == 168 && height == 69, "Default tracker is not compact.");
        require(x + width == screenWidth - 8 && Math.abs(2 * y + height - screenHeight) <= 1, "Right-center anchoring failed.");
        require(CampaignHudLayout.maxRows(screenHeight, 1) == 2, "Compact tracker row cap failed.");
        require(CampaignHudLayout.noticeY(screenHeight, y, height, true, 24, 1) == y + height + CampaignHudLayout.GAP, "Notice displaced or overlapped centered tracker.");
        require(CampaignHudLayout.x(screenWidth, width, 8, false) == 8 && CampaignHudLayout.y(screenHeight, height, false, 24) == 24, "Existing left/top configuration was lost.");

        int shortScreen = 180;
        int clampedY = CampaignHudLayout.y(shortScreen, height, true, 24);
        int above = CampaignHudLayout.noticeY(shortScreen, clampedY, height, true, 24, 1);
        require(clampedY + height <= CampaignHudLayout.bottom(shortScreen), "Tracker overlaps protected hotbar area.");
        require(above >= CampaignHudLayout.TOP && above + CampaignHudLayout.NOTICE_HEIGHT + CampaignHudLayout.GAP == clampedY, "Notice did not move above constrained tracker.");
        require(CampaignHudLayout.maxRows(120, 1) == 0, "Tiny viewport did not reduce objective rows.");
        require(CampaignHudLayout.y(120, CampaignHudLayout.trackerHeight(2, true, true), true, 24) == -1, "Oversized tracker rendered outside the safe area.");
        require(CampaignHudLayout.width(100, 1) < CampaignHudLayout.MIN_WIDTH, "Tiny viewport should hide tracker.");
        require(CampaignHudLayout.noticeY(screenHeight, -1, 0, true, 24, 1) == (screenHeight - CampaignHudLayout.NOTICE_HEIGHT) / 2, "Independent notice lost center anchoring.");
    }

    private static void verifyScaledAndMinimizedLayout()
    {
        int screenWidth = 683;
        int screenHeight = 273;
        double scale = CampaignHudLayout.scale(3, 67);
        require(scale == 2.0 / 3.0 && scale * 3 == 2, "HUD font is not two physical pixels per GUI texel at GUI scale 3.");
        require(CampaignHudLayout.scale(4, 67) == 0.75 && CampaignHudLayout.scale(2, 67) == 0.5, "HUD scale was not snapped to whole physical pixels.");
        require(CampaignHudLayout.scale(1, 67) == 1 && CampaignHudLayout.scale(3, 100) == 1, "Native-scale HUD behavior changed.");

        int logicalWidth = CampaignHudLayout.width(screenWidth, scale);
        int width = CampaignHudLayout.scaled(logicalWidth, scale);
        int height = CampaignHudLayout.scaled(CampaignHudLayout.trackerHeight(2, false, false), scale);
        int x = CampaignHudLayout.x(screenWidth, width, 8, true);
        int y = CampaignHudLayout.y(screenHeight, height, true, 24);
        require(width == 112 && height == 46, "Scaled tracker retained its full-size bounds.");
        require(x + width == screenWidth - 8 && Math.abs(2 * y + height - screenHeight) <= 1, "Scaled tracker lost its screen-space anchor.");

        int icon = CampaignHudLayout.scaled(CampaignHudLayout.BOOK_SIZE, scale);
        int iconX = CampaignHudLayout.x(screenWidth, icon, 8, true);
        int iconY = CampaignHudLayout.y(screenHeight, icon, true, 24);
        require(icon == 16 && iconX + icon == x + width && Math.abs(2 * iconY + icon - screenHeight) <= 1, "Minimized book is not compact or anchored to the tracker edge.");
        int noticeY = CampaignHudLayout.noticeY(screenHeight, iconY, icon, true, 24, scale);
        require(noticeY == iconY + icon + CampaignHudLayout.scaled(CampaignHudLayout.GAP, scale), "Notice overlaps or moves the minimized book.");
        require(noticeY + CampaignHudLayout.scaled(CampaignHudLayout.NOTICE_HEIGHT, scale) <= CampaignHudLayout.bottom(screenHeight), "Scaled notice crosses protected hotbar area.");
        require(CampaignHudLayout.maxRows(screenHeight, scale) == 2 && CampaignHudLayout.width(100, scale) >= CampaignHudLayout.MIN_WIDTH, "Scaled bounds incorrectly hide valid content.");
    }

    private static PlayerCampaignView active(long revision, int amount, int second, int optional, boolean ready)
    {
        // Optional objective intentionally precedes mandatory ones in authoring order.
        var objectives = List.of(
            new PlayerCampaignView.Objective("optional", "Optional", optional, 1, true, List.of()),
            new PlayerCampaignView.Objective("main", "Gather stone", amount, 2, false, List.of(), amount < 2 ? 3 : 0, amount < 2 ? List.of("PRIVATE_HINT") : List.of()),
            new PlayerCampaignView.Objective("second", "Craft a table", second, 1, false, List.of()));
        var active = new PlayerCampaignView.ActiveQuest("test:first", "Workshop", "Description", objectives, ready);
        return new PlayerCampaignView(SESSION, revision, true, false, Optional.of(active), List.of(), List.of());
    }

    private static PlayerCampaignView.CompletedQuest history()
    {
        return new PlayerCampaignView.CompletedQuest("test:first", "Workshop", "Description", List.of(new PlayerCampaignView.Objective("main", "Gather stone", 2, 2, false, List.of())));
    }

    private static PlayerCampaignView.RewardGroup rewards(boolean claimed)
    {
        return new PlayerCampaignView.RewardGroup("test:first", "Workshop", List.of(new PlayerCampaignView.Reward("xp", PlayerCampaignView.RewardKind.EXPERIENCE, 25, Optional.empty(), claimed)));
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
