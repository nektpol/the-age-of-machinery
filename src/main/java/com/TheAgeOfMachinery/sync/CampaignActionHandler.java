package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.TheAgeofMachinery;
import com.TheAgeOfMachinery.runtime.CampaignRuntime;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class CampaignActionHandler
{
    private static final Map<MinecraftServer, Map<UUID, ConnectionLedger>> LEDGERS = new IdentityHashMap<>();

    private record ConnectionLedger(Object connection, CampaignActionLedger ledger)
    {
    }

    private CampaignActionHandler()
    {
    }

    public static void handle(CampaignActionPayload request, IPayloadContext context)
    {
        if (!(context.player() instanceof ServerPlayer player)) return;
        MinecraftServer server = Objects.requireNonNull(player.getServer());
        if (!server.isSameThread()) throw new IllegalStateException("Campaign actions require the server thread.");
        if (server.getPlayerList().getPlayer(Objects.requireNonNull(player.getUUID())) != player) return;

        var activeRuntime = CampaignRuntime.findIfStarted(server);

        if (activeRuntime.isEmpty())
        {
            PacketDistributor.sendToPlayer(player, new CampaignActionResult(request.requestId(), CampaignActionResult.Status.REJECTED, -1));
            return;
        }

        CampaignRuntime runtime = activeRuntime.get();
        Map<UUID, ConnectionLedger> players = LEDGERS.computeIfAbsent(server, ignored -> new HashMap<>());
        ConnectionLedger connection = players.get(player.getUUID());

        if (connection == null || connection.connection() != context.connection())
        {
            connection = new ConnectionLedger(context.connection(), new CampaignActionLedger());
            players.put(player.getUUID(), connection);
        }

        CampaignActionResult.Status status;

        try
        {
            status = connection.ledger().execute(request, server.getTickCount(), () -> perform(runtime, player, request));
        }
        catch (RuntimeException exception)
        {
            TheAgeofMachinery.LOGGER.error("Campaign action failed for player {}", player.getUUID(), exception);
            status = CampaignActionResult.Status.REJECTED;
        }

        PacketDistributor.sendToPlayer(player, new CampaignActionResult(request.requestId(), status, runtime.getPlayerRevision(player)));
        if (status != CampaignActionResult.Status.TOO_MANY_REQUESTS) CampaignSyncService.queue(player);
    }

    private static CampaignActionResult.Status perform(CampaignRuntime runtime, ServerPlayer player, CampaignActionPayload request)
    {
        var rejection = CampaignActionPolicy.rejection(runtime.getPlayerView(player), request);
        if (rejection.isPresent()) return rejection.get();

        if (request.action() == CampaignActionPayload.Action.ADVANCE)
        {
            return switch (runtime.advanceQuest(player))
            {
                case NEXT_QUEST_STARTED, CAMPAIGN_COMPLETED -> CampaignActionResult.Status.SUCCESS;
                case MAIN_OBJECTIVES_INCOMPLETE -> CampaignActionResult.Status.MAIN_OBJECTIVES_INCOMPLETE;
                case NO_ACTIVE_QUEST -> CampaignActionResult.Status.NO_ACTIVE_QUEST;
                default -> CampaignActionResult.Status.REJECTED;
            };
        }

        if (request.action() == CampaignActionPayload.Action.REVEAL_HINT)
        {
            return runtime.revealHint(player, request.questId(), request.objectiveId(), request.hintLevel()) ? CampaignActionResult.Status.HINT_REVEALED : CampaignActionResult.Status.INVALID_REQUEST;
        }

        return switch (runtime.claimReward(player, request.questId(), request.rewardId()))
        {
            case SUCCESS -> CampaignActionResult.Status.SUCCESS;
            case NOT_FOUND -> CampaignActionResult.Status.NOT_EARNED;
            case ALREADY_CLAIMED -> CampaignActionResult.Status.ALREADY_CLAIMED;
            case DELIVERY_FAILED -> CampaignActionResult.Status.DELIVERY_FAILED;
            case CLAIM_IN_PROGRESS -> CampaignActionResult.Status.IN_PROGRESS;
            case REVIEW_REQUIRED -> CampaignActionResult.Status.REVIEW_REQUIRED;
        };
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Map<UUID, ConnectionLedger> players = LEDGERS.get(player.getServer());
        if (players != null) players.remove(player.getUUID());
        CampaignRuntime.findIfStarted(Objects.requireNonNull(player.getServer())).ifPresent(runtime -> runtime.forgetHints(player));
    }

    public static void onServerStopped(ServerStoppedEvent event)
    {
        LEDGERS.remove(event.getServer());
    }
}
