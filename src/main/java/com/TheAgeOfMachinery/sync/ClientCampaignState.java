package com.TheAgeOfMachinery.sync;

import java.util.Objects;
import java.util.Optional;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Accessed on the client main thread. Object tokens compare connection identity without loading client classes.
public final class ClientCampaignState
{
    private static Object connection;
    private static PlayerCampaignPayload latest;
    private static CampaignActionResult lastResult;
    private static final Set<UUID> PENDING_ACTIONS = new HashSet<>();

    private ClientCampaignState()
    {
    }

    public static void connected(Object token)
    {
        connection = Objects.requireNonNull(token);
        latest = null;
        lastResult = null;
        PENDING_ACTIONS.clear();
    }

    public static void disconnected(Object token)
    {
        if (token != null && token != connection) return;
        connection = null;
        latest = null;
        lastResult = null;
        PENDING_ACTIONS.clear();
    }

    public static boolean receive(Object token, PlayerCampaignPayload payload)
    {
        Objects.requireNonNull(payload);
        if (connection == null || token != connection) return false;

        if (latest != null)
        {
            if (!latest.view().sessionId().equals(payload.view().sessionId())) return false;
            if (payload.sequence() <= latest.sequence()) return false;
        }

        latest = payload;
        return true;
    }

    public static Optional<PlayerCampaignPayload> snapshot()
    {
        return Optional.ofNullable(latest);
    }

    public static boolean registerRequest(UUID requestId)
    {
        if (connection == null || latest == null || PENDING_ACTIONS.size() >= 16) return false;
        return PENDING_ACTIONS.add(Objects.requireNonNull(requestId));
    }

    public static void cancelRequest(UUID requestId)
    {
        PENDING_ACTIONS.remove(requestId);
    }

    public static boolean receiveResult(Object token, CampaignActionResult result)
    {
        Objects.requireNonNull(result);
        if (connection == null || token != connection || !PENDING_ACTIONS.remove(result.requestId())) return false;
        lastResult = result;
        return true;
    }

    public static Optional<CampaignActionResult> lastResult()
    {
        return Optional.ofNullable(lastResult);
    }
}
