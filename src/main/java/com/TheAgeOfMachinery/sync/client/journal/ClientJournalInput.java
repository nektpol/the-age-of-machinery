package com.TheAgeOfMachinery.sync.client.journal;

import com.TheAgeOfMachinery.sync.client.hud.CampaignHudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Objects;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "theageofmachinery", value = Dist.CLIENT)
public final class ClientJournalInput
{
    private static boolean openRequested;

    private ClientJournalInput()
    {
    }

    public static void requestOpen()
    {
        openRequested = true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event)
    {
        Minecraft minecraft = Minecraft.getInstance();

        while (JournalKeyMappings.TOGGLE_HUD.consumeClick())
        {
            if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || !CampaignHudConfig.SPEC.isLoaded()) continue;
            boolean enabled = CampaignHudConfig.toggleTracker();
            minecraft.player.displayClientMessage(Objects.requireNonNull(Component.literal(enabled ? "Quest tracker enabled." : "Quest tracker hidden.")), true);
        }

        while (JournalKeyMappings.MINIMIZE_HUD.consumeClick())
        {
            if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || !CampaignHudConfig.SPEC.isLoaded()) continue;
            CampaignHudConfig.toggleMinimized();
        }

        while (JournalKeyMappings.OPEN_JOURNAL.consumeClick()) requestOpen();
        if (!openRequested) return;

        openRequested = false;
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) return;

        minecraft.setScreen(new QuestJournalScreen());
    }
}
