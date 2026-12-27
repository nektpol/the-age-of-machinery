package com.TheAgeOfMachinery.sync.client.journal;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "theageofmachinery", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class JournalKeyMappings
{
    public static final KeyMapping OPEN_JOURNAL = new KeyMapping("key.theageofmachinery.journal", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.theageofmachinery");

    public static final KeyMapping TOGGLE_HUD = new KeyMapping("key.theageofmachinery.hud", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.theageofmachinery");

    public static final KeyMapping MINIMIZE_HUD = new KeyMapping("key.theageofmachinery.hud.minimize", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.theageofmachinery");

    private JournalKeyMappings()
    {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event)
    {
        event.register(OPEN_JOURNAL);
        event.register(TOGGLE_HUD);
        event.register(MINIMIZE_HUD);
    }
}
