package com.TheAgeOfMachinery.sync;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

// An intent, not an instruction to mutate a specific player's state.
public record CampaignActionRequest(UUID requestId, UUID sessionId, Kind kind, String questId, String rewardId)
{
    public static final int MAX_ID_LENGTH = 8192;
    private static final Pattern QUEST_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern REWARD_ID = Pattern.compile("[a-z0-9_./-]+");

    public enum Kind
    {
        ADVANCE,
        CLAIM
    }

    public CampaignActionRequest
    {
        Objects.requireNonNull(requestId);
        Objects.requireNonNull(sessionId);
        Objects.requireNonNull(kind);
        Objects.requireNonNull(questId);
        Objects.requireNonNull(rewardId);

        if (questId.length() > MAX_ID_LENGTH || !QUEST_ID.matcher(questId).matches()) throw new IllegalArgumentException("Invalid action quest ID.");
        if (kind == Kind.ADVANCE && !rewardId.isEmpty()) throw new IllegalArgumentException("Advance cannot specify a reward.");
        if (kind == Kind.CLAIM && (rewardId.length() > MAX_ID_LENGTH || !REWARD_ID.matcher(rewardId).matches())) throw new IllegalArgumentException("Invalid action reward ID.");
    }

    public static CampaignActionRequest advance(UUID sessionId, String expectedQuestId)
    {
        return new CampaignActionRequest(UUID.randomUUID(), sessionId, Kind.ADVANCE, expectedQuestId, "");
    }

    public static CampaignActionRequest claim(UUID sessionId, String questId, String rewardId)
    {
        return new CampaignActionRequest(UUID.randomUUID(), sessionId, Kind.CLAIM, questId, rewardId);
    }
}
