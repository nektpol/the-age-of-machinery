package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.sync.CampaignSyncService;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Objects;

public final class CampaignPlayerEvents
{
    private CampaignPlayerEvents()
    {
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        MinecraftServer server = Objects.requireNonNull(player.getServer(), "Player's Minecraft server cannot be null.");
        CampaignRuntime runtime = CampaignRuntime.get(server);

        runtime.initializePlayerCampaign(player);
        CampaignSyncService.queue(player);
    }
}
