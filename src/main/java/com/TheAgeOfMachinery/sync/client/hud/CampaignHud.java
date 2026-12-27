package com.TheAgeOfMachinery.sync.client.hud;

import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignPayload;
import com.TheAgeOfMachinery.sync.client.journal.JournalKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private static ItemStack bookIcon;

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
        double scale = CampaignHudLayout.scale(client.getWindow().getGuiScale(), CampaignHudConfig.SCALE_PERCENT.get());
        int width = CampaignHudLayout.width(screenWidth, scale);
        if (screenHeight < 120) return;

        int offset = CampaignHudConfig.HORIZONTAL_OFFSET.get();
        boolean rightAligned = CampaignHudConfig.RIGHT_ALIGNED.get();
        boolean centered = CampaignHudConfig.CENTER_VERTICALLY.get();
        int verticalOffset = CampaignHudConfig.VERTICAL_OFFSET.get();
        var notice = CampaignHudConfig.NOTIFICATIONS.get() ? ClientCampaignState.hudNotice().orElse(null) : null;
        int maxRows = CampaignHudLayout.maxRows(screenHeight, scale);

        if (payload != cached || maxRows != cachedRows)
        {
            tracker = CampaignHudModel.tracker(payload.view(), maxRows);
            cached = payload;
            cachedRows = maxRows;
        }

        Font font = client.font;
        int trackerY = -1;
        int trackerHeight = 0;

        if (CampaignHudConfig.TRACKER.get() && tracker.isPresent())
        {
            var model = tracker.get();
            boolean minimized = CampaignHudConfig.MINIMIZED.get();
            int logicalWidth = minimized ? CampaignHudLayout.BOOK_SIZE : width;
            int logicalHeight = minimized ? CampaignHudLayout.BOOK_SIZE : CampaignHudLayout.trackerHeight(model.objectives().size(), model.remainingObjectives() > 0, model.unclaimedRewards() > 0);
            trackerHeight = CampaignHudLayout.scaled(logicalHeight, scale);
            int trackerWidth = CampaignHudLayout.scaled(logicalWidth, scale);

            if ((minimized || width >= CampaignHudLayout.MIN_WIDTH) && trackerWidth <= screenWidth - 16)
            {
                trackerY = CampaignHudLayout.y(screenHeight, trackerHeight, centered, verticalOffset);

                if (trackerY >= 0)
                {
                    int x = CampaignHudLayout.x(screenWidth, trackerWidth, offset, rightAligned);
                    int y = trackerY;
                    renderScaled(graphics, x, y, scale, () ->
                    {
                        if (minimized) renderBook(graphics);
                        else renderTracker(graphics, font, model, 0, 0, logicalWidth, logicalHeight);
                    });
                }
            }
        }

        if (notice != null && width >= CampaignHudLayout.MIN_WIDTH)
        {
            int noticeY = CampaignHudLayout.noticeY(screenHeight, trackerY, trackerHeight, centered, verticalOffset, scale);
            int noticeX = CampaignHudLayout.x(screenWidth, CampaignHudLayout.scaled(width, scale), offset, rightAligned);

            if (noticeY >= 0) renderScaled(graphics, noticeX, noticeY, scale, () -> renderNotice(graphics, font, notice, 0, 0, width));
        }
    }

    private static void renderScaled(GuiGraphics graphics, int x, int y, double scale, Runnable draw)
    {
        graphics.pose().pushPose();

        try
        {
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale((float) scale, (float) scale, 1);
            draw.run();
        }
        finally
        {
            graphics.pose().popPose();
        }
    }

    private static void renderBook(GuiGraphics graphics)
    {
        int size = CampaignHudLayout.BOOK_SIZE;
        panel(graphics, 0, 0, size, size, ACCENT);

        if (bookIcon == null) bookIcon = new ItemStack(Items.BOOK);

        graphics.renderItem(bookIcon, (size - 16) / 2, (size - 16) / 2);
    }

    private static void renderTracker(GuiGraphics graphics, Font font, CampaignHudModel.Tracker tracker, int x, int y, int width, int h)
    {
        panel(graphics, x, y, width, h, ACCENT);
        int left = x + 6;
        int right = x + width - 6;
        int line = y + 4;

        drawTruncated(graphics, font, tracker.title(), left, line, right - left, TEXT);
        line += 11;
        if (tracker.campaignComplete()) drawTruncated(graphics, font, "All quests completed", left, line, right - left, COMPLETE);
        else if (tracker.ready()) drawTruncated(graphics, font, "Ready to advance", left, line, right - left, COMPLETE);
        else drawTruncated(graphics, font, "Mandatory: " + tracker.completedMandatory() + "/" + tracker.totalMandatory(), left, line, right - left, MUTED);
        line += 11;

        for (var objective : tracker.objectives())
        {
            String amount = objective.current() + "/" + objective.required();
            int amountX = right - font.width(amount);
            String name = (objective.optional() ? "Opt. " : "") + objective.description();
            drawTruncated(graphics, font, name, left, line, amountX - left - 5, objective.optional() ? MUTED : TEXT);
            graphics.drawString(font, amount, amountX, line, TEXT, false);
            graphics.fill(left, line + 10, right, line + 13, BORDER);
            int filled = (int) Math.round((right - left) * ((double) objective.current() / objective.required()));
            if (filled > 0) graphics.fill(left, line + 10, left + filled, line + 13, ACCENT);
            line += CampaignHudLayout.ROW_HEIGHT;
        }

        if (tracker.remainingObjectives() > 0)
        {
            drawTruncated(graphics, font, "+" + tracker.remainingObjectives() + " more in Journal", left, line, right - left, MUTED);
            line += CampaignHudLayout.EXTRA_HEIGHT;
        }

        if (tracker.unclaimedRewards() > 0)
        {
            drawTruncated(graphics, font, tracker.unclaimedRewards() + " unclaimed reward(s)", left, line, right - left, COMPLETE);
            line += CampaignHudLayout.EXTRA_HEIGHT;
        }

        String journalKey = JournalKeyMappings.OPEN_JOURNAL.getTranslatedKeyMessage().getString();
        String minimizeKey = JournalKeyMappings.MINIMIZE_HUD.getTranslatedKeyMessage().getString();
        drawTruncated(graphics, font, "Journal [" + journalKey + "]  Min [" + minimizeKey + "]", left, line, right - left, MUTED);
    }

    private static void renderNotice(GuiGraphics graphics, Font font, CampaignHudModel.Notice notice, int x, int y, int width)
    {
        panel(graphics, x, y, width, CampaignHudLayout.NOTICE_HEIGHT, COMPLETE);
        drawTruncated(graphics, font, notice.title(), x + 7, y + 6, width - 14, COMPLETE);
        drawTruncated(graphics, font, notice.detail(), x + 7, y + 17, width - 14, TEXT);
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
