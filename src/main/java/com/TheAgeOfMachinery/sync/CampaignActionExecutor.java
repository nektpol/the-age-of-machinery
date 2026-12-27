package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.quest.CampaignAdvancementResult;
import com.TheAgeOfMachinery.reward.RewardClaimResult;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public final class CampaignActionExecutor
{
    private CampaignActionExecutor()
    {
    }

    // All operations are bound to one authenticated player and run on the server thread.
    public static CampaignActionOutcome execute(CampaignActionRequest request, UUID sessionId, Supplier<Optional<String>> activeQuest, Supplier<CampaignAdvancementResult> advance, BiFunction<String, String, RewardClaimResult> claim)
    {
        if (!sessionId.equals(request.sessionId())) return CampaignActionOutcome.STALE_SESSION;

        if (request.kind() == CampaignActionRequest.Kind.ADVANCE)
        {
            if (activeQuest.get().filter(request.questId()::equals).isEmpty()) return CampaignActionOutcome.QUEST_NOT_ACTIVE;
            return CampaignActionOutcome.from(advance.get());
        }

        return CampaignActionOutcome.from(claim.apply(request.questId(), request.rewardId()));
    }
}
