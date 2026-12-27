package com.TheAgeOfMachinery.sync.client.hud;

import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignPayload;
import com.TheAgeOfMachinery.sync.client.journal.JournalKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.Optional;

@EventBusSubscriber(modid = "theageofmachinery", value = Dist.CLIENT)
public final class CampaignHud
{
    private static final int PANEL = 0xD91B2024;
    private static final int BORDER = 0xAF515961;
    private static final int ACCENT = 0xFFC99259;
    private static final int TEXT = 0xFFE9E6DF;
    private static final int MUTED = 0xFFB3B7BC;
    private static final int COMPLETE = 0xFF79C99B;

    private static PlayerCampaignPayload cached;
    private static Optional<CampaignHudModel.Tracker> tracker = Optional.empty();
    private static int cachedRows = -1;

    private CampaignHud()
    {
    }

    public static void clear()
    {
        cached = null;
        tracker = Optional.empty();
        cachedRows = -1;
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event)
    {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.screen != null || client.options.hideGui || client.getDebugOverlay().showDebugScreen()) return;
        if (client.options.keyPlayerList.isDown() || !CampaignHudConfig.SPEC.isLoaded()) return;

        var payload = ClientCampaignState.snapshot().orElse(null);
        if (payload == null)
        {
            clear();
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        int width = Math.min(216, Math.max(0, screenWidth - 16));
        if (width < 140 || screenHeight < 120) return;

        int offset = Math.min(CampaignHudConfig.HORIZONTAL_OFFSET.get(), screenWidth - width);
        int x = CampaignHudConfig.RIGHT_ALIGNED.get() ? screenWidth - width - offset : offset;
        int y = Math.min(CampaignHudConfig.VERTICAL_OFFSET.get(), Math.max(0, screenHeight - 108));
        int bottom = screenHeight - 56;
        var notice = CampaignHudConfig.NOTIFICATIONS.get() ? ClientCampaignState.hudNotice().orElse(null) : null;
        int trackerBottom = notice != null ? bottom - 38 : bottom;
        int maxRows = Math.max(0, Math.min(3, (trackerBottom - y - 65) / 20));

        if (payload != cached || maxRows != cachedRows)
        {
            tracker = CampaignHudModel.tracker(payload.view(), maxRows);
            cached = payload;
            cachedRows = maxRows;
        }

        Font font = client.font;
        if (CampaignHudConfig.TRACKER.get() && tracker.isPresent())
        {
            int height = renderTracker(graphics, font, tracker.get(), x, y, width, trackerBottom);
            if (height > 0) y += height + 4;
        }

        if (notice != null && y + 34 <= bottom) renderNotice(graphics, font, notice, x, y, width);
    }

    private static int renderTracker(GuiGraphics graphics, Font font, CampaignHudModel.Tracker tracker, int x, int y, int width, int bottom)
    {
        int h = 43 + tracker.objectives().size() * 20;
        if (tracker.remainingObjectives() > 0) h += 11;
        if (tracker.unclaimedRewards() > 0) h += 11;
        if (y + h > bottom) return 0;

        panel(graphics, x, y, width, h, ACCENT);
        int left = x + 7;
        int right = x + width - 7;
        int line = y + 6;

        drawTruncated(graphics, font, tracker.title(), left, line, right - left, TEXT);
        line += 13;
        if (tracker.campaignComplete()) drawTruncated(graphics, font, "All quests completed", left, line, right - left, COMPLETE);
        else if (tracker.ready()) drawTruncated(graphics, font, "Ready to advance", left, line, right - left, COMPLETE);
        else drawTruncated(graphics, font, "Mandatory: " + tracker.completedMandatory() + "/" + tracker.totalMandatory(), left, line, right - left, MUTED);
        line += 13;

        for (var objective : tracker.objectives())
        {
            String amount = objective.current() + "/" + objective.required();
            int amountX = right - font.width(amount);
            String name = (objective.optional() ? "Optional: " : "") + objective.description();
            drawTruncated(graphics, font, name, left, line, amountX - left - 5, objective.optional() ? MUTED : TEXT);
            graphics.drawString(font, amount, amountX, line, TEXT, false);
            graphics.fill(left, line + 12, right, line + 16, BORDER);
            int filled = (int) Math.round((right - left) * ((double) objective.current() / objective.required()));
            if (filled > 0) graphics.fill(left, line + 12, left + filled, line + 16, ACCENT);
            line += 20;
        }

        if (tracker.remainingObjectives() > 0)
        {
            drawTruncated(graphics, font, "+" + tracker.remainingObjectives() + " more in Journal", left, line, right - left, MUTED);
            line += 11;
        }

        if (tracker.unclaimedRewards() > 0)
        {
            drawTruncated(graphics, font, tracker.unclaimedRewards() + " unclaimed reward(s)", left, line, right - left, COMPLETE);
            line += 11;
        }

        String key = JournalKeyMappings.OPEN_JOURNAL.getTranslatedKeyMessage().getString();
        drawTruncated(graphics, font, "Journal [" + key + "]", left, line, right - left, MUTED);
        return h;
    }

    private static void renderNotice(GuiGraphics graphics, Font font, CampaignHudModel.Notice notice, int x, int y, int width)
    {
        panel(graphics, x, y, width, 34, COMPLETE);
        drawTruncated(graphics, font, notice.title(), x + 7, y + 6, width - 14, COMPLETE);
        drawTruncated(graphics, font, notice.detail(), x + 7, y + 19, width - 14, TEXT);
    }

    private static void panel(GuiGraphics graphics, int x, int y, int width, int height, int accent)
    {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x, y, x + 2, y + height, accent);
    }

    private static void drawTruncated(GuiGraphics graphics, Font font, String text, int x, int y, int maxWidth, int color)
    {
        if (maxWidth <= 0) return;
        if (font.width(text) > maxWidth)
        {
            int ellipsis = font.width("...");
            if (maxWidth < ellipsis) return;
            text = font.plainSubstrByWidth(text, maxWidth - ellipsis) + "...";
        }
        graphics.drawString(font, text, x, y, color, false);
    }
}
