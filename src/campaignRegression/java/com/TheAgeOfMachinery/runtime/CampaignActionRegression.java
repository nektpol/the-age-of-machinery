package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.quest.CampaignAdvancementResult;
import com.TheAgeOfMachinery.reward.ExperienceReward;
import com.TheAgeOfMachinery.reward.PlayerRewardInventory;
import com.TheAgeOfMachinery.sync.CampaignActionExecutor;
import com.TheAgeOfMachinery.sync.CampaignActionOutcome;
import com.TheAgeOfMachinery.sync.CampaignActionRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class CampaignActionRegression
{
    public static void main(String[] arguments)
    {
        UUID session = UUID.randomUUID();
        String first = "test:first";
        String second = "test:second";
        String rewardId = "main_xp";
        var firstAdvance = CampaignActionRequest.advance(session, first);
        var active = new AtomicReference<>(first);
        var advancementCalls = new AtomicInteger();

        // Simulate the runtime's authority boundary: it alone decides whether progression is permitted.
        var rejected = CampaignActionExecutor.execute(firstAdvance, session, () -> Optional.of(active.get()), () ->
        {
            advancementCalls.incrementAndGet();
            return CampaignAdvancementResult.MAIN_OBJECTIVES_INCOMPLETE;
        }, (quest, reward) -> { throw new AssertionError("Advance called claim."); });
        require(rejected == CampaignActionOutcome.OBJECTIVES_INCOMPLETE && active.get().equals(first), "Incomplete quest advanced.");

        var accepted = CampaignActionExecutor.execute(firstAdvance, session, () -> Optional.of(active.get()), () ->
        {
            advancementCalls.incrementAndGet();
            active.set(second);
            return CampaignAdvancementResult.NEXT_QUEST_STARTED;
        }, (quest, reward) -> { throw new AssertionError("Advance called claim."); });
        require(accepted == CampaignActionOutcome.NEXT_QUEST_STARTED, "Successful advance did not report success.");

        var replay = CampaignActionExecutor.execute(firstAdvance, session, () -> Optional.of(active.get()), () ->
        {
            throw new AssertionError("Replay attempted to advance the next quest.");
        }, (quest, reward) -> { throw new AssertionError("Advance called claim."); });
        require(replay == CampaignActionOutcome.QUEST_NOT_ACTIVE && advancementCalls.get() == 2, "Old request was not rejected.");
        require(CampaignActionExecutor.execute(firstAdvance, UUID.randomUUID(), () -> { throw new AssertionError("Stale session accessed player state."); }, () -> { throw new AssertionError("Stale session mutated state."); }, (quest, reward) -> { throw new AssertionError("Stale session claimed reward."); }) == CampaignActionOutcome.STALE_SESSION, "Wrong session accepted.");

        // Actual reward inventory, not a synthetic success result.
        PlayerRewardInventory owner = new PlayerRewardInventory(UUID.randomUUID());
        PlayerRewardInventory other = new PlayerRewardInventory(UUID.randomUUID());
        owner.unlockRewards(first, List.of(new ExperienceReward(rewardId, 25)));
        AtomicInteger delivered = new AtomicInteger();

        var claim = CampaignActionRequest.claim(session, first, rewardId);
        require(claim(claim, session, other, delivered) == CampaignActionOutcome.REWARD_NOT_AVAILABLE && delivered.get() == 0, "Other player's reward was exposed.");
        require(claim(CampaignActionRequest.claim(session, second, rewardId), session, owner, delivered) == CampaignActionOutcome.REWARD_NOT_AVAILABLE, "Future reward was claimable.");
        require(claim(CampaignActionRequest.claim(session, first, "missing"), session, owner, delivered) == CampaignActionOutcome.REWARD_NOT_AVAILABLE, "Invalid reward was claimable.");
        require(claim(claim, session, owner, delivered) == CampaignActionOutcome.CLAIMED && delivered.get() == 25, "Earned reward delivery failed.");
        require(claim(claim, session, owner, delivered) == CampaignActionOutcome.ALREADY_CLAIMED && delivered.get() == 25, "Replayed claim delivered again.");
        require(claim(CampaignActionRequest.claim(session, first, rewardId), session, owner, delivered) == CampaignActionOutcome.ALREADY_CLAIMED && delivered.get() == 25, "A new request ID bypassed duplicate protection.");

        expectFailure(() -> CampaignActionRequest.advance(session, "first"));
        expectFailure(() -> CampaignActionRequest.claim(session, first, ""));
        expectFailure(() -> CampaignActionRequest.claim(session, first, "bad reward"));
        expectFailure(() -> CampaignActionRequest.advance(session, "test:" + "a".repeat(CampaignActionRequest.MAX_ID_LENGTH)));
        expectFailure(() -> new CampaignActionRequest(UUID.randomUUID(), session, CampaignActionRequest.Kind.ADVANCE, first, rewardId));

        System.out.println("PASS: action routing, stale session/quest, mandatory rejection mapping, real reward inventory ownership and duplicate delivery, bounded identifiers.");
    }

    private static CampaignActionOutcome claim(CampaignActionRequest request, UUID session, PlayerRewardInventory inventory, AtomicInteger delivered)
    {
        return CampaignActionExecutor.execute(request, session, () -> { throw new AssertionError("Claim accessed current quest."); }, () -> { throw new AssertionError("Claim called advance."); }, (quest, reward) -> inventory.claimReward(quest, reward, definition ->
        {
            delivered.addAndGet(definition.amount());
            return true;
        }));
    }

    private static void expectFailure(Runnable action)
    {
        try
        {
            action.run();
        }
        catch (IllegalArgumentException expected)
        {
            return;
        }

        throw new AssertionError("Invalid action request was accepted.");
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
