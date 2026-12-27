package com.TheAgeOfMachinery.sync;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

// Accessed on the client main thread. Object tokens compare connection identity without loading client classes.
public final class ClientCampaignState
{
    public enum ActionState
    {
        DISCONNECTED,
        WAITING_FOR_SNAPSHOT,
        READY,
        WAITING_FOR_RESULT,
        WAITING_FOR_REVISION,
        RECONNECT_REQUIRED
    }

    private record PendingAction(UUID requestId, long expectedRevision)
    {
    }

    private static Object connection;
    private static PlayerCampaignPayload latest;
    private static CampaignActionResult lastResult;
    private static PendingAction pending;
    private static long requiredRevision = -1;
    private static boolean reconnectRequired;

    private ClientCampaignState()
    {
    }

    public static void connected(Object token)
    {
        connection = Objects.requireNonNull(token);
        reset();
    }

    public static void disconnected(Object token)
    {
        if (token != null && token != connection) return;
        connection = null;
        reset();
    }

    private static void reset()
    {
        latest = null;
        lastResult = null;
        pending = null;
        requiredRevision = -1;
        reconnectRequired = false;
    }

    public static boolean receive(Object token, PlayerCampaignPayload payload)
    {
        Objects.requireNonNull(payload);
        if (connection == null || token != connection || reconnectRequired) return false;

        if (latest != null)
        {
            if (!latest.view().sessionId().equals(payload.view().sessionId())) return false;
            if (payload.sequence() <= latest.sequence()) return false;
            if (payload.view().playerRevision() < latest.view().playerRevision()) return false;
        }

        latest = payload;
        if (payload.view().playerRevision() >= requiredRevision) requiredRevision = -1;
        return true;
    }

    public static Optional<PlayerCampaignPayload> snapshot()
    {
        return Optional.ofNullable(latest);
    }

    public static ActionState actionState()
    {
        if (connection == null) return ActionState.DISCONNECTED;
        if (reconnectRequired) return ActionState.RECONNECT_REQUIRED;
        if (latest == null) return ActionState.WAITING_FOR_SNAPSHOT;
        if (pending != null) return ActionState.WAITING_FOR_RESULT;
        if (requiredRevision >= 0) return ActionState.WAITING_FOR_REVISION;
        return ActionState.READY;
    }

    public static boolean registerRequest(UUID requestId)
    {
        Objects.requireNonNull(requestId);
        if (actionState() != ActionState.READY || latest == null) return false;

        pending = new PendingAction(requestId, latest.view().playerRevision());
        lastResult = null;
        return true;
    }

    public static void cancelRequest(UUID requestId)
    {
        if (pending != null && pending.requestId().equals(requestId)) pending = null;
    }

    public static boolean receiveResult(Object token, CampaignActionResult result)
    {
        Objects.requireNonNull(result);
        if (connection == null || token != connection || pending == null || !pending.requestId().equals(result.requestId())) return false;

        long expectedRevision = pending.expectedRevision();
        pending = null;
        lastResult = result;

        if (result.status() == CampaignActionResult.Status.WRONG_SESSION || result.playerRevision() < expectedRevision || (result.status() == CampaignActionResult.Status.SUCCESS && result.playerRevision() == expectedRevision))
        {
            latest = null;
            requiredRevision = -1;
            reconnectRequired = true;
            return true;
        }

        if (latest == null || latest.view().playerRevision() < result.playerRevision()) requiredRevision = result.playerRevision();
        return true;
    }

    public static Optional<CampaignActionResult> lastResult()
    {
        return Optional.ofNullable(lastResult);
    }
}
