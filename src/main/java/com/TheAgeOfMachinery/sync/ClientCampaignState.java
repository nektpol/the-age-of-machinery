package com.TheAgeOfMachinery.sync;

import com.TheAgeOfMachinery.sync.client.hud.CampaignHudFeedback;
import com.TheAgeOfMachinery.sync.client.hud.CampaignHudModel;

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

    private record HintExpectation(String questId, String objectiveId, int level)
    {
        boolean satisfied(PlayerCampaignView view)
        {
            var active = view.activeQuest().orElse(null);
            if (active == null || !active.id().equals(questId)) return true;

            for (var objective : active.objectives())
            {
                if (objective.id().equals(objectiveId)) return objective.complete() || objective.hintCount() == 0 || objective.revealedHints().size() >= level;
            }

            return true;
        }
    }

    private record PendingAction(UUID requestId, long expectedRevision, HintExpectation hint, boolean diagnostic)
    {
    }

    private static final CampaignHudFeedback HUD_FEEDBACK = new CampaignHudFeedback();
    private static Object connection;
    private static PlayerCampaignPayload latest;
    private static CampaignActionResult lastResult;
    private static PendingAction pending;
    private static long requiredRevision = -1;
    private static HintExpectation requiredHint;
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
        HUD_FEEDBACK.clear();
        lastResult = null;
        pending = null;
        requiredRevision = -1;
        requiredHint = null;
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

        HUD_FEEDBACK.accept(latest == null ? null : latest.view(), payload.view(), System.nanoTime());
        latest = payload;
        if (payload.view().playerRevision() >= requiredRevision) requiredRevision = -1;
        if (requiredHint != null && requiredHint.satisfied(payload.view())) requiredHint = null;
        return true;
    }

    public static Optional<PlayerCampaignPayload> snapshot()
    {
        return Optional.ofNullable(latest);
    }

    public static Optional<CampaignHudModel.Notice> hudNotice()
    {
        return HUD_FEEDBACK.visible(System.nanoTime());
    }

    public static ActionState actionState()
    {
        if (connection == null) return ActionState.DISCONNECTED;
        if (reconnectRequired) return ActionState.RECONNECT_REQUIRED;
        if (latest == null) return ActionState.WAITING_FOR_SNAPSHOT;
        if (pending != null) return ActionState.WAITING_FOR_RESULT;
        if (requiredRevision >= 0 || requiredHint != null) return ActionState.WAITING_FOR_REVISION;
        return ActionState.READY;
    }

    public static boolean registerRequest(UUID requestId)
    {
        return register(requestId, null, false);
    }

    public static boolean registerDiagnosticRequest(UUID requestId)
    {
        return register(requestId, null, true);
    }

    public static boolean isDiagnosticRequest(UUID requestId)
    {
        return pending != null && pending.diagnostic() && pending.requestId().equals(requestId);
    }

    public static boolean registerHintRequest(UUID requestId, String questId, String objectiveId, int level)
    {
        return register(requestId, new HintExpectation(Objects.requireNonNull(questId), Objects.requireNonNull(objectiveId), level), false);
    }

    private static boolean register(UUID requestId, HintExpectation hint, boolean diagnostic)
    {
        Objects.requireNonNull(requestId);
        if (actionState() != ActionState.READY || latest == null) return false;

        pending = new PendingAction(requestId, latest.view().playerRevision(), hint, diagnostic);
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
        HintExpectation hint = pending.hint();
        pending = null;
        lastResult = result;

        if (result.status() == CampaignActionResult.Status.WRONG_SESSION || result.playerRevision() < expectedRevision || (result.status() == CampaignActionResult.Status.SUCCESS && result.playerRevision() == expectedRevision) || (result.status() == CampaignActionResult.Status.HINT_REVEALED && hint == null))
        {
            latest = null;
            HUD_FEEDBACK.clear();
            requiredRevision = -1;
            requiredHint = null;
            reconnectRequired = true;
            return true;
        }

        if (latest == null || latest.view().playerRevision() < result.playerRevision()) requiredRevision = result.playerRevision();
        if (result.status() == CampaignActionResult.Status.HINT_REVEALED && hint != null && (latest == null || !hint.satisfied(latest.view()))) requiredHint = hint;
        return true;
    }

    public static Optional<CampaignActionResult> lastResult()
    {
        return Optional.ofNullable(lastResult);
    }
}
