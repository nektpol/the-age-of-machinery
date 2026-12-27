package com.TheAgeOfMachinery.sync.client;

import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignView;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.Objects;
import java.util.function.BooleanSupplier;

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
        var root = Commands.literal("tamclient");
        root.then(Commands.literal("state").executes(context -> inspect(context.getSource())));
        root.then(Commands.literal("advance").executes(context -> advanceActive(context.getSource())).then(Commands.argument("expectedQuest", ResourceLocationArgument.id()).executes(context -> advance(context.getSource(), ResourceLocationArgument.getId(context, "expectedQuest").toString()))));
        root.then(Commands.literal("claim").then(Commands.argument("quest", ResourceLocationArgument.id()).then(Commands.argument("reward", StringArgumentType.string()).executes(context -> claim(context.getSource(), ResourceLocationArgument.getId(context, "quest").toString(), StringArgumentType.getString(context, "reward"))))));
        event.getDispatcher().register(root);
    }

    private static int advanceActive(CommandSourceStack source)
    {
        var active = ClientCampaignState.snapshot().flatMap(payload -> payload.view().activeQuest());

        if (active.isEmpty())
        {
            message(source, "No active quest in the client campaign snapshot.");
            return 0;
        }

        return advance(source, active.get().id());
    }

    private static int advance(CommandSourceStack source, String expectedQuestId)
    {
        return send(source, () -> ClientCampaignActions.advance(expectedQuestId));
    }

    private static int claim(CommandSourceStack source, String questId, String rewardId)
    {
        return send(source, () -> ClientCampaignActions.claim(questId, rewardId));
    }

    private static int send(CommandSourceStack source, BooleanSupplier action)
    {
        try
        {
            if (action.getAsBoolean()) return 1;
            message(source, "No campaign snapshot received on this connection.");
        }
        catch (IllegalArgumentException exception)
        {
            message(source, "Invalid campaign action identifier.");
        }

        return 0;
    }

    private static int inspect(CommandSourceStack source)
    {
        var snapshot = ClientCampaignState.snapshot();

        if (snapshot.isEmpty())
        {
            message(source, "No campaign snapshot received on this connection.");
            return 0;
        }

        var payload = snapshot.get();
        PlayerCampaignView view = payload.view();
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
