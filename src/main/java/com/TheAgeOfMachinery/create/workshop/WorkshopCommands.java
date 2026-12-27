package com.TheAgeOfMachinery.create.workshop;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Objects;
import java.util.UUID;

final class WorkshopCommands
{
    private WorkshopCommands()
    {
    }

    static void register(RegisterCommandsEvent event)
    {
        event.getDispatcher().register(Commands.literal("tamworkshop")
            .then(Commands.literal("info").executes(context -> WorkshopInteractions.info(context.getSource().getPlayerOrException())))
            .then(Commands.literal("list").executes(context -> WorkshopInteractions.list(context.getSource().getPlayerOrException())))
            .then(Commands.literal("open").executes(context -> WorkshopInteractions.setRegistration(context.getSource().getPlayerOrException(), true)))
            .then(Commands.literal("close").executes(context -> WorkshopInteractions.setRegistration(context.getSource().getPlayerOrException(), false)))
            .then(Commands.literal("cancel").executes(context -> WorkshopInteractions.cancel(context.getSource().getPlayerOrException())))
            .then(Commands.literal("leave").executes(context -> WorkshopInteractions.leaveCurrent(context.getSource().getPlayerOrException()))
                .then(Commands.argument("id", Objects.requireNonNull(StringArgumentType.word())).executes(WorkshopCommands::leave)))
            .then(Commands.literal("admin").requires(source -> source.hasPermission(2))
                .then(Commands.literal("remove")
                    .then(Commands.argument("id", Objects.requireNonNull(StringArgumentType.word())).executes(WorkshopCommands::remove)))));
    }

    private static int leave(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        ServerPlayer player = context.getSource().getPlayerOrException();

        try
        {
            return WorkshopInteractions.leave(player, UUID.fromString(StringArgumentType.getString(context, "id")));
        }
        catch (IllegalArgumentException exception)
        {
            return WorkshopInteractions.message(player, "Invalid workshop ID. Use /tamworkshop list.", false);
        }
    }

    private static int remove(CommandContext<CommandSourceStack> context)
    {
        CommandSourceStack source = context.getSource();
        UUID id;

        try
        {
            id = UUID.fromString(StringArgumentType.getString(context, "id"));
        }
        catch (IllegalArgumentException exception)
        {
            source.sendFailure(Objects.requireNonNull(Component.literal("Invalid workshop ID.")));
            return 0;
        }

        if (WorkshopSavedData.get(source.getServer()).remove(id) != WorkshopDirectory.Result.REMOVED)
        {
            source.sendFailure(Objects.requireNonNull(Component.literal("Workshop not found.")));
            return 0;
        }

        source.sendSuccess(() -> Objects.requireNonNull(Component.literal("Workshop removed. Personal machine ownership is unchanged.")), true);
        return 1;
    }
}
