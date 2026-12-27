package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.TheAgeofMachinery;
import com.TheAgeOfMachinery.quest.QuestDefinition;
import com.TheAgeOfMachinery.runtime.CampaignRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Objects;

public final class CampaignNetwork
{
    private CampaignNetwork()
    {
    }

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var registrar = event.registrar("2");
        registrar.playToClient(Objects.requireNonNull(PlayerCampaignPayload.TYPE), Objects.requireNonNull(PlayerCampaignPayload.CODEC), (payload, context) -> ClientCampaignState.receive(context.connection(), payload));
        registrar.playToServer(Objects.requireNonNull(CampaignActionPayload.TYPE), Objects.requireNonNull(CampaignActionPayload.CODEC), CampaignNetwork::handleAction);
        registrar.playToClient(Objects.requireNonNull(CampaignActionResultPayload.TYPE), Objects.requireNonNull(CampaignActionResultPayload.CODEC), CampaignNetwork::handleResult);
    }

    private static void handleAction(CampaignActionPayload payload, IPayloadContext context)
    {
        if (!(context.player() instanceof ServerPlayer player)) return;
        var server = player.getServer();
        if (server == null || !server.isSameThread() || server.getPlayerList().getPlayer(Objects.requireNonNull(player.getUUID())) != player) return;

        var request = payload.request();
        var runtime = CampaignRuntime.findIfStarted(server);
        CampaignActionOutcome outcome = CampaignActionOutcome.UNAVAILABLE;

        if (runtime.isPresent())
        {
            var campaign = runtime.get();

            try
            {
                outcome = CampaignActionExecutor.execute(request, campaign.getSessionId(), () -> campaign.getActiveQuestDefinition(player).map(QuestDefinition::id), () -> campaign.advanceQuest(player), (questId, rewardId) -> campaign.claimReward(player, questId, rewardId));
            }
            catch (RuntimeException exception)
            {
                TheAgeofMachinery.LOGGER.error("Campaign action failed for player {}", player.getUUID(), exception);
            }
        }

        context.reply(new CampaignActionResultPayload(request.requestId(), request.sessionId(), outcome));
    }

    private static void handleResult(CampaignActionResultPayload payload, IPayloadContext context)
    {
        if (!ClientCampaignState.matchesSession(context.connection(), payload.sessionId())) return;

        context.player().displayClientMessage(Objects.requireNonNull(Component.literal(Objects.requireNonNull(payload.outcome().message()))), false);
    }
}
