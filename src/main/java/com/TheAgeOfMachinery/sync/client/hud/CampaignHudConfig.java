package com.TheAgeOfMachinery.sync.client.hud;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CampaignHudConfig
{
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue TRACKER;
    public static final ModConfigSpec.BooleanValue MINIMIZED;
    public static final ModConfigSpec.IntValue SCALE_PERCENT;
    public static final ModConfigSpec.BooleanValue NOTIFICATIONS;
    public static final ModConfigSpec.BooleanValue RIGHT_ALIGNED;
    public static final ModConfigSpec.BooleanValue CENTER_VERTICALLY;
    public static final ModConfigSpec.IntValue HORIZONTAL_OFFSET;
    public static final ModConfigSpec.IntValue VERTICAL_OFFSET;

    static
    {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("questHud");
        TRACKER = builder.comment("Show the active quest tracker. Toggle in game via the configured key or /tamclient hud.").define("tracker", true);
        MINIMIZED = builder.comment("Collapse the tracker into a book icon. Toggle with the Minimize / Expand Quest Tracker key.").define("minimized", false);
        SCALE_PERCENT = builder.comment("Quest HUD size as a percentage of the Minecraft GUI scale, snapped to whole framebuffer pixels for crisp text.").defineInRange("scalePercent", 67, 50, 100);
        NOTIFICATIONS = builder.comment("Show brief notifications for observed quest milestones.").define("notifications", true);
        RIGHT_ALIGNED = builder.comment("Anchor the tracker and notices to the right instead of the left.").define("rightAligned", true);
        CENTER_VERTICALLY = builder.comment("Center the tracker vertically. Disable to use verticalOffset from the top.").define("centerVertically", true);
        HORIZONTAL_OFFSET = builder.comment("Distance from the selected screen edge in GUI pixels.").defineInRange("horizontalOffset", 8, 0, 200);
        VERTICAL_OFFSET = builder.comment("Distance from the top in GUI pixels when centerVertically is disabled.").defineInRange("verticalOffset", 24, 0, 200);
        builder.pop();
        SPEC = builder.build();
    }

    private CampaignHudConfig()
    {
    }

    public static void toggleMinimized()
    {
        MINIMIZED.set(!MINIMIZED.get());
        SPEC.save();
    }

    public static boolean toggleTracker()
    {
        boolean enabled = !TRACKER.get();
        TRACKER.set(enabled);
        SPEC.save();
        return enabled;
    }
}
