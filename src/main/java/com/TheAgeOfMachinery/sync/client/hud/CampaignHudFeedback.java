package com.TheAgeOfMachinery.sync.client.hud;

import com.TheAgeOfMachinery.sync.PlayerCampaignView;

import java.util.Optional;

public final class CampaignHudFeedback
{
    private static final long NOTICE_DURATION_NANOS = 5_000_000_000L;
    private static final long MAX_AGE_NANOS = 30_000_000_000L;
    private CampaignHudModel.Notice notice;
    private long received;
    private long started;
    private boolean shown;

    public void accept(PlayerCampaignView previous, PlayerCampaignView current, long now)
    {
        if (previous == null || !previous.sessionId().equals(current.sessionId())) clear();

        CampaignHudModel.transition(previous, current).ifPresent(next ->
        {
            notice = next;
            received = now;
            shown = false;
        });
    }

    public Optional<CampaignHudModel.Notice> visible(long now)
    {
        if (notice == null) return Optional.empty();
        if (now - received >= MAX_AGE_NANOS || (shown && now - started >= NOTICE_DURATION_NANOS))
        {
            clear();
            return Optional.empty();
        }

        if (!shown)
        {
            started = now;
            shown = true;
        }
        return Optional.ofNullable(notice);
    }

    public void clear()
    {
        notice = null;
        received = 0;
        started = 0;
        shown = false;
    }
}
