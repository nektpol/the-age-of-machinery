package com.TheAgeOfMachinery.sync.client;

import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignView;
import com.TheAgeOfMachinery.sync.CampaignActionPayload;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Objects;
import java.util.UUID;

@EventBusSubscriber(modid = "theageofmachinery", value = Dist.CLIENT)
public final class ClientCampaignEvents
{
    private ClientCampaignEvents()
    {
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event)
    {
        ClientCampaignState.connected(event.getConnection());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
    {
        ClientCampaignState.disconnected(event.getConnection());
    }

    @SubscribeEvent
    public static void registerCommands(RegisterClientCommandsEvent event)
    {
        event.getDispatcher().register(Commands.literal("tamclient")
            .then(Commands.literal("state").executes(context -> inspect(context.getSource())))
            .then(Commands.literal("advance").executes(context -> sendAdvance(context.getSource())))
            .then(Commands.literal("claim")
                .then(Commands.argument("questId", Objects.requireNonNull(ResourceLocationArgument.id()))
                    .then(Commands.argument("rewardId", Objects.requireNonNull(StringArgumentType.word()))
                        .executes(context -> send(context.getSource(), CampaignActionPayload.Action.CLAIM, ResourceLocationArgument.getId(Objects.requireNonNull(context), "questId").toString(), StringArgumentType.getString(context, "rewardId")))))));
    }

    private static int sendAdvance(CommandSourceStack source)
    {
        var snapshot = ClientCampaignState.snapshot();

        if (snapshot.isEmpty() || snapshot.get().view().activeQuest().isEmpty())
        {
            message(source, "No active quest is available in the client snapshot. Action state: " + ClientCampaignState.actionState());
            return 0;
        }

        return send(source, CampaignActionPayload.Action.ADVANCE, snapshot.get().view().activeQuest().get().id(), "");
    }

    private static int send(CommandSourceStack source, CampaignActionPayload.Action action, String questId, String rewardId)
    {
        var snapshot = ClientCampaignState.snapshot();

        if (snapshot.isEmpty())
        {
            message(source, "Campaign actions are not ready: " + ClientCampaignState.actionState());
            return 0;
        }

        UUID requestId = UUID.randomUUID();
        var view = snapshot.get().view();

        if (!ClientCampaignState.registerRequest(requestId))
        {
            message(source, "Campaign actions are not ready: " + ClientCampaignState.actionState());
            return 0;
        }

        try
        {
            PacketDistributor.sendToServer(new CampaignActionPayload(requestId, view.sessionId(), view.playerRevision(), action, questId, rewardId));
            return 1;
        }
        catch (RuntimeException exception)
        {
            ClientCampaignState.cancelRequest(requestId);
            message(source, "The campaign request could not be sent; check the connection and identifiers.");
            return 0;
        }
    }

    private static int inspect(CommandSourceStack source)
    {
        var snapshot = ClientCampaignState.snapshot();

        if (snapshot.isEmpty())
        {
            message(source, "No campaign snapshot received on this connection. Action state: " + ClientCampaignState.actionState());
            return 0;
        }

        var payload = snapshot.get();
        PlayerCampaignView view = payload.view();
        ClientCampaignState.lastResult().ifPresent(result -> message(source, "Last campaign action: " + result.status() + "; server revision " + result.playerRevision()));
        message(source, "Campaign actions: " + ClientCampaignState.actionState());
        message(source, "Campaign snapshot #" + payload.sequence() + "; player revision " + view.playerRevision() + "; initialized=" + view.initialized() + "; complete=" + view.campaignComplete());

        if (view.activeQuest().isPresent())
        {
            var active = view.activeQuest().get();
            message(source, "Active: " + active.id() + " - " + active.title() + "; canAdvance=" + active.canAdvance());

            for (var objective : active.objectives())
            {
                message(source, objective.id() + ": " + objective.currentAmount() + "/" + objective.requiredAmount() + (objective.optional() ? " (optional)" : ""));
            }
        }

        message(source, "Completed history: " + view.history().size() + "; earned reward groups: " + view.rewards().size());

        for (var group : view.rewards())
        {
            for (var reward : group.entries())
            {
                message(source, group.questId() + "/" + reward.id() + ": " + reward.amount() + " " + reward.itemId().orElse("XP") + (reward.claimed() ? " (claimed)" : " (available)"));
            }
        }

        return 1;
    }

    private static void message(CommandSourceStack source, String text)
    {
        source.sendSuccess(() -> Objects.requireNonNull(Component.literal(Objects.requireNonNull(text))), false);
    }
}
