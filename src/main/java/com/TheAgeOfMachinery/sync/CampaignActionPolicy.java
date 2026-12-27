package com.TheAgeOfMachinery.sync;

import java.util.Optional;

public final class CampaignActionPolicy
{
    private CampaignActionPolicy()
    {
    }

    public static Optional<CampaignActionResult.Status> rejection(PlayerCampaignView current, CampaignActionPayload request)
    {
        if (!current.sessionId().equals(request.sessionId())) return Optional.of(CampaignActionResult.Status.WRONG_SESSION);
        if (current.playerRevision() != request.expectedRevision()) return Optional.of(CampaignActionResult.Status.STALE_STATE);

        if (request.action() == CampaignActionPayload.Action.ADVANCE || request.action() == CampaignActionPayload.Action.REVEAL_HINT)
        {
            if (current.activeQuest().isEmpty()) return Optional.of(CampaignActionResult.Status.NO_ACTIVE_QUEST);
            if (!current.activeQuest().get().id().equals(request.questId())) return Optional.of(CampaignActionResult.Status.STALE_STATE);
        }

        // Readiness, entitlement and delivery remain the runtime's responsibility.
        return Optional.empty();
    }
}
