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
    static final int GAP = 4;
    static final int TOP = 8;
    static final int HOTBAR_CLEARANCE = 56;
    static final int MAX_ROWS = 2;

    private CampaignHudLayout()
    {
    }

    static int width(int screenWidth)
    {
        return Math.min(WIDTH, Math.max(0, screenWidth - 16));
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

    static int maxRows(int screenHeight)
    {
        // Reserve room for both the remaining-objectives and unclaimed-rewards lines.
        return Math.max(0, Math.min(MAX_ROWS, (bottom(screenHeight) - TOP - BASE_HEIGHT - 2 * EXTRA_HEIGHT) / ROW_HEIGHT));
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
    static int noticeY(int screenHeight, int trackerY, int trackerHeight, boolean centerVertically, int verticalOffset)
    {
        if (trackerY < 0 || trackerHeight <= 0) return y(screenHeight, NOTICE_HEIGHT, centerVertically, verticalOffset);

        int below = trackerY + trackerHeight + GAP;
        if (below + NOTICE_HEIGHT <= bottom(screenHeight)) return below;

        int above = trackerY - GAP - NOTICE_HEIGHT;
        return above >= TOP ? above : -1;
    }
}
