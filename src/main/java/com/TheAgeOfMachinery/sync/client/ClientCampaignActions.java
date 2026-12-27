package com.TheAgeOfMachinery.sync.client;

import com.TheAgeOfMachinery.sync.CampaignActionPayload;
import com.TheAgeOfMachinery.sync.CampaignActionRequest;
import com.TheAgeOfMachinery.sync.ClientCampaignState;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientCampaignActions
{
    private ClientCampaignActions()
    {
    }

    public static boolean advance(String expectedQuestId)
    {
        var snapshot = ClientCampaignState.snapshot();
        if (snapshot.isEmpty()) return false;

        PacketDistributor.sendToServer(new CampaignActionPayload(CampaignActionRequest.advance(snapshot.get().view().sessionId(), expectedQuestId)));
        return true;
    }

    public static boolean claim(String questId, String rewardId)
    {
        var snapshot = ClientCampaignState.snapshot();
        if (snapshot.isEmpty()) return false;

        PacketDistributor.sendToServer(new CampaignActionPayload(CampaignActionRequest.claim(snapshot.get().view().sessionId(), questId, rewardId)));
        return true;
    }
}
