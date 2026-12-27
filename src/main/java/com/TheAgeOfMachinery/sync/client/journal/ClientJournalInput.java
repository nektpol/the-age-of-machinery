package com.TheAgeOfMachinery.sync.client.journal;

import net.minecraft.client.Minecraft;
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
        while (JournalKeyMappings.OPEN_JOURNAL.consumeClick()) requestOpen();
        if (!openRequested) return;

        openRequested = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) return;

        minecraft.setScreen(new QuestJournalScreen());
    }
}
