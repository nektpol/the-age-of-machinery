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
        Objects.requireNonNull(expected);

        if (ClientCampaignState.actionState() != ClientCampaignState.ActionState.READY) return SendResult.NOT_READY;
        if (ClientCampaignState.snapshot().orElse(null) != expected) return SendResult.STALE_VIEW;

        UUID requestId = UUID.randomUUID();
        if (!ClientCampaignState.registerRequest(requestId)) return SendResult.NOT_READY;

        try
        {
            var view = expected.view();
            PacketDistributor.sendToServer(new CampaignActionPayload(requestId, view.sessionId(), view.playerRevision(), action, questId, rewardId));
            return SendResult.SENT;
        }
        catch (RuntimeException exception)
        {
            ClientCampaignState.cancelRequest(requestId);
            return SendResult.SEND_FAILED;
        }
    }
}
