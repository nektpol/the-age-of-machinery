package com.TheAgeOfMachinery.sync.client;

import com.TheAgeOfMachinery.sync.CampaignActionPayload;
import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignPayload;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Objects;
import java.util.UUID;

public final class ClientCampaignActions
{
    public enum SendResult
    {
        SENT,
        NOT_READY,
        STALE_VIEW,
        SEND_FAILED
    }

    private ClientCampaignActions()
    {
    }

    // The displayed snapshot is the request precondition; never silently target a newer quest.
    public static SendResult send(PlayerCampaignPayload expected, CampaignActionPayload.Action action, String questId, String rewardId)
    {
        return send(expected, action, questId, rewardId, "", 0, false);
    }

    public static SendResult sendDiagnostic(PlayerCampaignPayload expected, CampaignActionPayload.Action action, String questId, String rewardId)
    {
        return send(expected, action, questId, rewardId, "", 0, true);
    }

    public static SendResult revealHint(PlayerCampaignPayload expected, String questId, String objectiveId, int level)
    {
        return send(expected, CampaignActionPayload.Action.REVEAL_HINT, questId, "", objectiveId, level, false);
    }

    private static SendResult send(PlayerCampaignPayload expected, CampaignActionPayload.Action action, String questId, String rewardId, String objectiveId, int hintLevel, boolean diagnostic)
    {
        Objects.requireNonNull(expected);

        if (ClientCampaignState.actionState() != ClientCampaignState.ActionState.READY) return SendResult.NOT_READY;
        if (ClientCampaignState.snapshot().orElse(null) != expected) return SendResult.STALE_VIEW;

        UUID requestId = UUID.randomUUID();
        boolean registered = action == CampaignActionPayload.Action.REVEAL_HINT
            ? ClientCampaignState.registerHintRequest(requestId, questId, objectiveId, hintLevel)
            : diagnostic ? ClientCampaignState.registerDiagnosticRequest(requestId) : ClientCampaignState.registerRequest(requestId);
        if (!registered) return SendResult.NOT_READY;

        try
        {
            var view = expected.view();
            PacketDistributor.sendToServer(new CampaignActionPayload(requestId, view.sessionId(), view.playerRevision(), action, questId, rewardId, objectiveId, hintLevel));
            return SendResult.SENT;
        }
        catch (RuntimeException exception)
        {
            ClientCampaignState.cancelRequest(requestId);
            return SendResult.SEND_FAILED;
        }
    }
}
