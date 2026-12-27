package com.TheAgeOfMachinery.sync.client.hud;

/** Compact tracker geometry in unscaled Minecraft GUI coordinates. */
public final class CampaignHudLayout
{
    static final int WIDTH = 168;
    static final int MIN_WIDTH = 126;
    static final int ROW_HEIGHT = 16;
    static final int BASE_HEIGHT = 37;
    static final int EXTRA_HEIGHT = 10;
    static final int NOTICE_HEIGHT = 32;
    static final int BOOK_SIZE = 24;
    static final int GAP = 4;
    static final int TOP = 8;
    static final int HOTBAR_CLEARANCE = 56;
    static final int MAX_ROWS = 2;

    private CampaignHudLayout()
    {
    }

    /** Align the text scale to whole physical pixels rather than fractional font texels. */
    static double scale(double guiScale, int percent)
    {
        if (guiScale <= 1) return 1;

        int pixels = Math.max(1, (int) Math.round(guiScale * percent / 100.0));
        return Math.min(1, pixels / guiScale);
    }

    static int scaled(int length, double scale)
    {
        return (int) Math.ceil(length * scale);
    }

    static int width(int screenWidth, double scale)
    {
        return Math.min(WIDTH, Math.max(0, (int) Math.floor((screenWidth - 16) / scale)));
    }

    static int x(int screenWidth, int width, int offset, boolean rightAligned)
    {
        int inset = Math.min(Math.max(0, offset), Math.max(0, screenWidth - width));
        return rightAligned ? screenWidth - width - inset : inset;
    }

    static int bottom(int screenHeight)
    {
        return screenHeight - HOTBAR_CLEARANCE;
    }

    static int maxRows(int screenHeight, double scale)
    {
        // Reserve room for both the remaining-objectives and unclaimed-rewards lines.
        int available = (int) Math.floor((bottom(screenHeight) - TOP) / scale);
        return Math.max(0, Math.min(MAX_ROWS, (available - BASE_HEIGHT - 2 * EXTRA_HEIGHT) / ROW_HEIGHT));
    }

    static int trackerHeight(int rows, boolean moreObjectives, boolean unclaimedRewards)
    {
        return BASE_HEIGHT + rows * ROW_HEIGHT + (moreObjectives ? EXTRA_HEIGHT : 0) + (unclaimedRewards ? EXTRA_HEIGHT : 0);
    }

    /** Returns -1 if the panel cannot fit above the protected bottom area. */
    static int y(int screenHeight, int height, boolean centerVertically, int verticalOffset)
    {
        int maximum = bottom(screenHeight) - height;
        if (maximum < TOP) return -1;

        int requested = centerVertically ? (screenHeight - height) / 2 : verticalOffset;
        return Math.max(TOP, Math.min(requested, maximum));
    }

    /** Prefer a separate notice immediately below the tracker without moving the tracker. */
    static int noticeY(int screenHeight, int trackerY, int trackerHeight, boolean centerVertically, int verticalOffset, double scale)
    {
        int height = scaled(NOTICE_HEIGHT, scale);
        int gap = scaled(GAP, scale);
        if (trackerY < 0 || trackerHeight <= 0) return y(screenHeight, height, centerVertically, verticalOffset);

        int below = trackerY + trackerHeight + gap;
        if (below + height <= bottom(screenHeight)) return below;

        int above = trackerY - gap - height;
        return above >= TOP ? above : -1;
    }
}
