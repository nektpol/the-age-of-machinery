package com.TheAgeOfMachinery.sync;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.network.chat.Component;

import java.util.Objects;

public final class CampaignNetwork
{
    private CampaignNetwork()
    {
    }

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var registrar = event.registrar("3");
        registrar.playToClient(Objects.requireNonNull(PlayerCampaignPayload.TYPE), Objects.requireNonNull(PlayerCampaignPayload.CODEC), (payload, context) -> ClientCampaignState.receive(context.connection(), payload));
        registrar.playToServer(Objects.requireNonNull(CampaignActionPayload.TYPE), Objects.requireNonNull(CampaignActionPayload.CODEC), CampaignActionHandler::handle);
        registrar.playToClient(Objects.requireNonNull(CampaignActionResult.TYPE), Objects.requireNonNull(CampaignActionResult.CODEC), (result, context) ->
        {
            boolean diagnostic = ClientCampaignState.isDiagnosticRequest(result.requestId());
            if (ClientCampaignState.receiveResult(context.connection(), result) && diagnostic)
            {
                context.player().displayClientMessage(Objects.requireNonNull(Component.literal("Campaign action: " + result.status())), false);
            }
        });
    }
}
