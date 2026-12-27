package com.TheAgeOfMachinery.command;

import com.TheAgeOfMachinery.TheAgeofMachinery;
import com.TheAgeOfMachinery.runtime.CampaignRuntime;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

/** Production diagnostics and deliberate reconciliation; no arbitrary progress or reward grant. */
public final class CampaignAdminCommands
{
    private enum Action
    {
        INSPECT, CONFIRM_DELIVERED, CONFIRM_NOT_DELIVERED
    }

    private CampaignAdminCommands()
    {
    }

    public static void register(RegisterCommandsEvent event)
    {
        event.getDispatcher().register(Commands.literal("tamadmin").requires(source -> source.hasPermission(2))
            .then(Commands.literal("reloadstatus").executes(context -> report(context.getSource(), CampaignRuntime.get(context.getSource().getServer()).getLastReloadStatus())))
            .then(Commands.literal("recovery").requires(source -> source.hasPermission(4))
                .then(action("inspect", Action.INSPECT))
                .then(action("confirm_delivered", Action.CONFIRM_DELIVERED))
                .then(action("confirm_not_delivered", Action.CONFIRM_NOT_DELIVERED))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, Action action)
    {
        return Commands.literal(Objects.requireNonNull(name))
            .then(Commands.argument("playerUuid", Objects.requireNonNull(StringArgumentType.word()))
                .then(Commands.argument("questId", Objects.requireNonNull(ResourceLocationArgument.id()))
                    .then(Commands.argument("rewardId", Objects.requireNonNull(StringArgumentType.string()))
                        .executes(context -> execute(context, action)))));
    }

    private static int execute(CommandContext<CommandSourceStack> context, Action action)
    {
        CommandSourceStack source = context.getSource();
        if (!source.hasPermission(4)) return 0;

        try
        {
            UUID playerId = UUID.fromString(StringArgumentType.getString(context, "playerUuid"));
            String questId = ResourceLocationArgument.getId(context, "questId").toString();
            String rewardId = StringArgumentType.getString(context, "rewardId");
            CampaignRuntime runtime = CampaignRuntime.get(source.getServer());

            if (action == Action.INSPECT) return report(source, runtime.inspectClaim(playerId, questId, rewardId));
            boolean delivered = action == Action.CONFIRM_DELIVERED;

            if (!runtime.resolveClaim(playerId, questId, rewardId, delivered)) throw new IllegalStateException("No available entitlement with a recoverable claim intent.");
            TheAgeofMachinery.LOGGER.warn("Administrator {} reconciled claim {} {}/{}: {}", source.getTextName(), playerId, questId, rewardId, action);
            return report(source, delivered ? "Entitlement marked claimed without delivering anything." : "Intent cleared. The player may retry the existing earned reward.");
        }
        catch (IOException | RuntimeException exception)
        {
            source.sendFailure(Objects.requireNonNull(Component.literal("Claim recovery refused: " + exception.getMessage())));
            return 0;
        }
    }

    private static int report(CommandSourceStack source, String message)
    {
        source.sendSuccess(() -> Objects.requireNonNull(Component.literal(message)), false);
        return 1;
    }
}
