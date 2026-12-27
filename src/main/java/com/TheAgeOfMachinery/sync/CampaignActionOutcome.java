package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.quest.CampaignAdvancementResult;
import com.TheAgeOfMachinery.reward.RewardClaimResult;

public enum CampaignActionOutcome
{
    NEXT_QUEST_STARTED("Next quest started."),
    CAMPAIGN_COMPLETED("Campaign completed."),
    QUEST_NOT_ACTIVE("That quest is no longer active."),
    OBJECTIVES_INCOMPLETE("Complete the mandatory objectives first."),
    CLAIMED("Reward claimed."),
    REWARD_NOT_AVAILABLE("That reward is not available."),
    ALREADY_CLAIMED("That reward has already been claimed."),
    DELIVERY_FAILED("Reward delivery failed. You may try again."),
    CLAIM_IN_PROGRESS("Reward claim is already in progress."),
    STALE_SESSION("Campaign session changed. Reconnect before trying again."),
    UNAVAILABLE("Campaign actions are currently unavailable.");

    private final String message;

    CampaignActionOutcome(String message)
    {
        this.message = message;
    }

    public String message()
    {
        return message;
    }

    public static CampaignActionOutcome from(CampaignAdvancementResult result)
    {
        return switch (result)
        {
            case NEXT_QUEST_STARTED -> NEXT_QUEST_STARTED;
            case CAMPAIGN_COMPLETED -> CAMPAIGN_COMPLETED;
            case NO_ACTIVE_QUEST -> QUEST_NOT_ACTIVE;
            case MAIN_OBJECTIVES_INCOMPLETE -> OBJECTIVES_INCOMPLETE;
            case REWARDS_ALREADY_UNLOCKED, INVALID_CAMPAIGN_STATE -> UNAVAILABLE;
        };
    }

    public static CampaignActionOutcome from(RewardClaimResult result)
    {
        return switch (result)
        {
            case SUCCESS -> CLAIMED;
            case NOT_FOUND -> REWARD_NOT_AVAILABLE;
            case ALREADY_CLAIMED -> ALREADY_CLAIMED;
            case DELIVERY_FAILED -> DELIVERY_FAILED;
            case CLAIM_IN_PROGRESS -> CLAIM_IN_PROGRESS;
        };
    }
}
