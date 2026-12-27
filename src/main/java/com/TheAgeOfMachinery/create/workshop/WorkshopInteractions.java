package com.TheAgeOfMachinery.create.workshop;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

final class WorkshopInteractions
{
    private record Selection(String dimension, BlockPos first)
    {
    }

    private static final Map<MinecraftServer, Map<UUID, Selection>> SELECTIONS = new IdentityHashMap<>();

    private WorkshopInteractions()
    {
    }

    static int selectCorner(ServerPlayer player, BlockPos position)
    {
        ServerLevel level = player.serverLevel();
        WorkshopSavedData data = WorkshopSavedData.get(level.getServer());
        String dimension = dimension(level);
        if (!validCorner(level, position)) return message(player, "Choose a loaded block within the world border and build height.", false);

        Map<UUID, Selection> selections = SELECTIONS.computeIfAbsent(level.getServer(), ignored -> new HashMap<>());
        Selection first = selections.get(player.getUUID());

        if (first == null || !first.dimension().equals(dimension))
        {
            if (at(data, level, position) != null) return message(player, "That block is already in a workshop. Choose a corner outside it.", false);
            selections.put(player.getUUID(), new Selection(dimension, position.immutable()));
            return message(player, "Workshop corner 1: " + position.toShortString() + ". Sneak-use the registrar on the opposite corner.", true);
        }

        if (position.equals(first.first())) return message(player, "Choose a different second corner.", false);
        if (!withinWorld(level, first.first())) return message(player, "The first corner is outside the current world limits. Use /tamworkshop cancel.", false);

        try
        {
            BlockPos start = first.first();
            WorkshopBounds bounds = WorkshopBounds.between(dimension, start.getX(), start.getY(), start.getZ(), position.getX(), position.getY(), position.getZ());
            Workshop workshop = data.create(player.getUUID(), bounds);
            clearSelection(player);
            return message(player, "Workshop registered " + bounds.coordinates() + ". Registration is closed. Sneak-use in the air inside your workshop or /tamworkshop open to invite members. ID: " + workshop.id(), true);
        }
        catch (IllegalArgumentException exception)
        {
            return message(player, exception.getMessage() + " Choose another corner or /tamworkshop cancel.", false);
        }
    }

    static int interact(ServerPlayer player, BlockPos position)
    {
        ServerLevel level = player.serverLevel();
        WorkshopSavedData data = WorkshopSavedData.get(level.getServer());
        Workshop workshop = at(data, level, position);
        if (workshop == null) return message(player, "No workshop here. Sneak-use the registrar on two opposite blocks to register one.", false);
        if (workshop.isMember(player.getUUID())) return describe(player, workshop);
        if (!containsPlayer(workshop, player)) return message(player, "Stand inside the workshop, then use the registrar to join.", false);

        WorkshopDirectory.Result result = data.join(workshop.id(), player.getUUID());
        if (result == WorkshopDirectory.Result.JOINED)
        {
            clearSelection(player);
            return message(player, "Joined workshop. Your registered machines inside the area now share quest credit with its members.", true);
        }

        return describeResult(player, result);
    }

    static int toggleRegistration(ServerPlayer player)
    {
        Workshop workshop = current(player);
        if (workshop == null)
        {
            if (clearSelection(player)) return message(player, "Workshop corner selection cancelled.", true);
            return message(player, "Stand in your workshop to open or close registration.", false);
        }

        return setRegistration(player, !workshop.registrationOpen());
    }

    static int setRegistration(ServerPlayer player, boolean open)
    {
        Workshop workshop = current(player);
        if (workshop == null) return message(player, "Stand inside a workshop you belong to.", false);
        return describeResult(player, data(player).setRegistration(workshop.id(), player.getUUID(), open));
    }

    static int info(ServerPlayer player)
    {
        Workshop workshop = current(player);
        return workshop == null ? message(player, "No workshop at your position.", false) : describe(player, workshop);
    }

    static int list(ServerPlayer player)
    {
        var workshops = data(player).memberships(player.getUUID());
        if (workshops.isEmpty()) return message(player, "You do not belong to any workshops.", true);
        for (Workshop workshop : workshops) describe(player, workshop);
        return workshops.size();
    }

    static int leaveCurrent(ServerPlayer player)
    {
        Workshop workshop = current(player);
        if (workshop == null) return message(player, "Stand inside a workshop or use /tamworkshop leave <id>.", false);
        return leave(player, workshop.id());
    }

    static int leave(ServerPlayer player, UUID id)
    {
        return describeResult(player, data(player).leave(id, player.getUUID()));
    }

    static int cancel(ServerPlayer player)
    {
        return message(player, clearSelection(player) ? "Workshop corner selection cancelled." : "No pending workshop selection.", true);
    }

    private static WorkshopSavedData data(ServerPlayer player)
    {
        return WorkshopSavedData.get(Objects.requireNonNull(player.getServer()));
    }

    private static Workshop current(ServerPlayer player)
    {
        return at(data(player), player.serverLevel(), player.blockPosition());
    }

    private static Workshop at(WorkshopSavedData data, ServerLevel level, BlockPos pos)
    {
        return data.at(dimension(level), pos.getX(), pos.getY(), pos.getZ()).orElse(null);
    }

    private static boolean containsPlayer(Workshop workshop, ServerPlayer player)
    {
        BlockPos pos = player.blockPosition();
        return workshop.bounds().contains(dimension(player.serverLevel()), pos.getX(), pos.getY(), pos.getZ());
    }

    private static String dimension(ServerLevel level)
    {
        return level.dimension().location().toString();
    }

    private static boolean withinWorld(ServerLevel level, BlockPos pos)
    {
        return pos.getY() >= level.getMinBuildHeight() && pos.getY() < level.getMaxBuildHeight() && level.getWorldBorder().isWithinBounds(pos);
    }

    private static boolean validCorner(ServerLevel level, BlockPos pos)
    {
        return withinWorld(level, pos) && level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static int describe(ServerPlayer player, Workshop workshop)
    {
        return message(player, "Workshop " + workshop.id() + " · " + workshop.bounds().dimension() + " " + workshop.bounds().coordinates() + " · " + workshop.members().size() + " member(s) · Registration " + (workshop.registrationOpen() ? "open" : "closed") + (workshop.isMember(player.getUUID()) ? " · You are a member." : " · You are not a member."), true);
    }

    private static int describeResult(ServerPlayer player, WorkshopDirectory.Result result)
    {
        return switch (result)
        {
            case JOINED -> message(player, "Joined workshop.", true);
            case ALREADY_MEMBER -> message(player, "You already belong to this workshop.", true);
            case REGISTRATION_CLOSED -> message(player, "Workshop registration is closed. Ask a member to open it.", false);
            case FULL -> message(player, "Workshop member limit reached.", false);
            case MEMBERSHIP_LIMIT -> message(player, "Your workshop membership limit has been reached.", false);
            case OPENED -> message(player, "Workshop registration opened. Players may join with a registrar.", true);
            case CLOSED -> message(player, "Workshop registration closed. Existing members remain.", true);
            case UNCHANGED -> message(player, "Workshop registration is already in the requested state.", true);
            case NOT_MEMBER -> message(player, "You are not a member of this workshop.", false);
            case NOT_FOUND -> message(player, "Workshop not found.", false);
            case LEFT -> message(player, "Left workshop. Your personal machine ownership is unchanged.", true);
            case REMOVED -> message(player, "Workshop removed after its last member left. Personal machine ownership is unchanged.", true);
        };
    }

    static int message(ServerPlayer player, String text, boolean success)
    {
        player.displayClientMessage(Objects.requireNonNull(Component.literal(Objects.requireNonNull(text))), false);
        return success ? 1 : 0;
    }

    private static boolean clearSelection(ServerPlayer player)
    {
        MinecraftServer server = player.getServer();
        Map<UUID, Selection> selections = SELECTIONS.get(server);
        if (selections == null) return false;
        boolean removed = selections.remove(player.getUUID()) != null;
        if (selections.isEmpty()) SELECTIONS.remove(server);
        return removed;
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event)
    {
        if (event.getEntity() instanceof ServerPlayer player) clearSelection(player);
    }

    static void onServerStopped(ServerStoppedEvent event)
    {
        SELECTIONS.remove(event.getServer());
    }
}
