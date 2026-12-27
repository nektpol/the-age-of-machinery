package com.TheAgeOfMachinery.runtime;

import com.TheAgeOfMachinery.sync.CampaignActionLedger;
import com.TheAgeOfMachinery.sync.CampaignActionPayload;
import com.TheAgeOfMachinery.sync.CampaignActionPolicy;
import com.TheAgeOfMachinery.sync.CampaignActionResult;
import com.TheAgeOfMachinery.sync.ClientCampaignState;
import com.TheAgeOfMachinery.sync.PlayerCampaignPayload;
import com.TheAgeOfMachinery.sync.PlayerCampaignView;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public final class CampaignActionRegression
{
    public static void main(String[] arguments)
    {
        UUID session = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        var active = new PlayerCampaignView.ActiveQuest("test:first", "First", "First description", List.of(new PlayerCampaignView.Objective("main", "Main", 0, 1, false, List.of())), false);
        var view = new PlayerCampaignView(session, 4, true, false, Optional.of(active), List.of(), List.of());
        var advance = new CampaignActionPayload(requestId, session, 4, CampaignActionPayload.Action.ADVANCE, active.id(), "");
        var claim = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.CLAIM, "test:completed", "main_xp");

        var hint = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.REVEAL_HINT, active.id(), "", "main", 1);
        require(CampaignActionPolicy.rejection(view, hint).isEmpty(), "Fresh hint request rejected.");
        var futureHint = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.REVEAL_HINT, "test:future", "", "main", 1);
        require(CampaignActionPolicy.rejection(view, futureHint).orElseThrow() == CampaignActionResult.Status.STALE_STATE, "Future quest hint accepted.");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Objects.requireNonNull(Unpooled.buffer()));
        try
        {
            CampaignActionPayload.CODEC.encode(buffer, advance);
            require(advance.equals(CampaignActionPayload.CODEC.decode(buffer)), "Advance request changed during serialization.");
            buffer.clear();
            CampaignActionPayload.CODEC.encode(buffer, claim);
            require(claim.equals(CampaignActionPayload.CODEC.decode(buffer)), "Claim request changed during serialization.");

            buffer.clear();
            CampaignActionPayload.CODEC.encode(buffer, hint);
            require(hint.equals(CampaignActionPayload.CODEC.decode(buffer)), "Hint request changed during serialization.");

            for (CampaignActionResult.Status status : CampaignActionResult.Status.values())
            {
                buffer.clear();
                var result = new CampaignActionResult(requestId, status, 5);
                CampaignActionResult.CODEC.encode(buffer, result);
                require(result.equals(CampaignActionResult.CODEC.decode(buffer)), "Action result changed during serialization.");
            }

            buffer.clear();
            var unavailable = new CampaignActionResult(requestId, CampaignActionResult.Status.REJECTED, -1);
            CampaignActionResult.CODEC.encode(buffer, unavailable);
            require(unavailable.equals(CampaignActionResult.CODEC.decode(buffer)), "Unavailable revision sentinel changed during serialization.");
        }
        finally
        {
            buffer.release();
        }

        var fields = Arrays.stream(CampaignActionPayload.class.getRecordComponents()).map(component -> component.getName()).collect(Collectors.toSet());
        require(fields.equals(java.util.Set.of("requestId", "sessionId", "expectedRevision", "action", "questId", "rewardId", "objectiveId", "hintLevel")), "Action wire format unexpectedly contains authority fields.");
        require(CampaignActionPolicy.rejection(view, advance).isEmpty(), "Fresh request was rejected by freshness checks.");
        var wrongSession = new CampaignActionPayload(UUID.randomUUID(), UUID.randomUUID(), 4, CampaignActionPayload.Action.ADVANCE, active.id(), "");
        require(CampaignActionPolicy.rejection(view, wrongSession).orElseThrow() == CampaignActionResult.Status.WRONG_SESSION, "Old server session was accepted.");
        var stale = new CampaignActionPayload(UUID.randomUUID(), session, 3, CampaignActionPayload.Action.ADVANCE, active.id(), "");
        require(CampaignActionPolicy.rejection(view, stale).orElseThrow() == CampaignActionResult.Status.STALE_STATE, "Old player revision was accepted.");
        var wrongQuest = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.ADVANCE, "test:previous", "");
        require(CampaignActionPolicy.rejection(view, wrongQuest).orElseThrow() == CampaignActionResult.Status.STALE_STATE, "Old quest selection was accepted.");
        var finished = new PlayerCampaignView(session, 4, true, true, Optional.empty(), List.of(), List.of());
        require(CampaignActionPolicy.rejection(finished, advance).orElseThrow() == CampaignActionResult.Status.NO_ACTIVE_QUEST, "No-active-quest advance was accepted.");

        CampaignActionLedger ledger = new CampaignActionLedger();
        AtomicInteger operations = new AtomicInteger();
        var success = ledger.execute(advance, 1, () ->
        {
            operations.incrementAndGet();
            return CampaignActionResult.Status.SUCCESS;
        });
        require(success == CampaignActionResult.Status.SUCCESS, "First operation failed.");
        require(ledger.execute(advance, 1, () -> { throw new AssertionError("Duplicate operation executed."); }) == CampaignActionResult.Status.SUCCESS, "Cached result was not returned.");
        var changed = new CampaignActionPayload(requestId, session, 4, CampaignActionPayload.Action.CLAIM, "test:completed", "main_xp");
        require(ledger.execute(changed, 1, () -> { throw new AssertionError("Altered replay executed."); }) == CampaignActionResult.Status.INVALID_REQUEST, "Request ID reuse with a different body was accepted.");
        require(operations.get() == 1, "Replay caused extra side effects.");

        var reentrant = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.ADVANCE, active.id(), "");
        ledger.execute(reentrant, 2, () ->
        {
            require(ledger.execute(reentrant, 2, () -> { throw new AssertionError("Reentrant operation executed."); }) == CampaignActionResult.Status.IN_PROGRESS, "Reentrant request was not guarded.");
            return CampaignActionResult.Status.SUCCESS;
        });

        var failed = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.ADVANCE, active.id(), "");
        try
        {
            ledger.execute(failed, 20, () -> { throw new IllegalStateException("Injected failure"); });
            throw new AssertionError("Injected operation exception was swallowed.");
        }
        catch (IllegalStateException expected)
        {
            require(ledger.execute(failed, 20, () -> { throw new AssertionError("Failed operation was retried."); }) == CampaignActionResult.Status.REJECTED, "Failed operation did not retain a terminal result.");
        }

        CampaignActionLedger limited = new CampaignActionLedger();
        for (int index = 0; index < 8; index++)
        {
            var request = new CampaignActionPayload(UUID.randomUUID(), session, 4, CampaignActionPayload.Action.ADVANCE, active.id(), "");
            require(limited.execute(request, 0, () -> CampaignActionResult.Status.SUCCESS) == CampaignActionResult.Status.SUCCESS, "Normal rate was rejected.");
        }
        require(limited.execute(claim, 0, () -> { throw new AssertionError("Rate-limited action executed."); }) == CampaignActionResult.Status.TOO_MANY_REQUESTS, "Request rate was not bounded.");
        require(limited.execute(claim, 20, () -> CampaignActionResult.Status.SUCCESS) == CampaignActionResult.Status.SUCCESS, "Rate window did not reset.");

        verifyClientConsistency(view);

        verifyHintReconciliation(session);
        verifyDiagnosticRouting(session);
        System.out.println("PASS: action/result codecs, authority-free requests, freshness/replay/rate guards, connection-bound correlation, monotonic revisions and action/snapshot reconciliation.");
    }

    private static void verifyDiagnosticRouting(UUID session)
    {
        Object token = new Object();
        ClientCampaignState.connected(token);
        var view = new PlayerCampaignView(session, 4, true, true, Optional.empty(), List.of(), List.of());
        require(ClientCampaignState.receive(token, new PlayerCampaignPayload(1, view)), "Initial diagnostic view rejected.");
        UUID ordinary = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(ordinary), "Ordinary request rejected.");
        require(!ClientCampaignState.isDiagnosticRequest(ordinary), "Journal request leaked to diagnostic chat.");
        require(ClientCampaignState.receiveResult(token, new CampaignActionResult(ordinary, CampaignActionResult.Status.NOT_EARNED, 4)), "Ordinary result rejected.");
        UUID diagnostic = UUID.randomUUID();
        require(ClientCampaignState.registerDiagnosticRequest(diagnostic), "Diagnostic request rejected.");
        require(ClientCampaignState.isDiagnosticRequest(diagnostic) && !ClientCampaignState.isDiagnosticRequest(ordinary), "Diagnostic result routing not request-bound.");
        require(ClientCampaignState.receiveResult(token, new CampaignActionResult(diagnostic, CampaignActionResult.Status.NOT_EARNED, 4)), "Diagnostic result rejected.");
        require(!ClientCampaignState.isDiagnosticRequest(diagnostic), "Consumed diagnostic request retained.");
        ClientCampaignState.disconnected(token);
    }

    private static void verifyHintReconciliation(UUID session)
    {
        Object token = new Object();
        ClientCampaignState.connected(token);
        var objective = new PlayerCampaignView.Objective("main", "Main", 0, 1, false, List.of(), 3, List.of());
        var active = new PlayerCampaignView.ActiveQuest("test:hint", "Hint test", "Description", List.of(objective), false);
        var view = new PlayerCampaignView(session, 4, true, false, Optional.of(active), List.of(), List.of());
        require(ClientCampaignState.receive(token, new PlayerCampaignPayload(1, view)), "Initial hint view rejected.");
        UUID request = UUID.randomUUID();
        require(ClientCampaignState.registerHintRequest(request, active.id(), objective.id(), 1), "Hint request registration failed.");
        require(ClientCampaignState.receiveResult(token, new CampaignActionResult(request, CampaignActionResult.Status.HINT_REVEALED, 4)), "Hint result not accepted.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_REVISION, "Hint acknowledgement unlocked before disclosure snapshot.");
        require(ClientCampaignState.receive(token, new PlayerCampaignPayload(2, view)), "Same-revision initial view rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_REVISION, "Unrelated refresh released hint request.");
        var revealed = new PlayerCampaignView.Objective("main", "Main", 0, 1, false, List.of(), 3, List.of("Nudge"));
        var hinted = new PlayerCampaignView(session, 4, true, false, Optional.of(new PlayerCampaignView.ActiveQuest(active.id(), "Hint test", "Description", List.of(revealed), false)), List.of(), List.of());
        require(ClientCampaignState.receive(token, new PlayerCampaignPayload(3, hinted)), "Disclosure snapshot rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Matching hint snapshot did not release actions.");
        ClientCampaignState.disconnected(token);
    }

    private static void verifyClientConsistency(PlayerCampaignView view)
    {
        Object connection = new Object();
        Object otherConnection = new Object();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID thirdId = UUID.randomUUID();
        ClientCampaignState.connected(connection);
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_SNAPSHOT, "Client was ready before receiving its initial snapshot.");
        require(!ClientCampaignState.registerRequest(firstId), "Request allowed before an initial snapshot.");
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(1, view)), "Initial snapshot rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Client not ready after initial snapshot.");

        // Result arrives before its authoritative mutation snapshot.
        require(ClientCampaignState.registerRequest(firstId), "Action was not registered.");
        require(!ClientCampaignState.registerRequest(secondId), "Second action was accepted while the first was pending.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_RESULT, "In-flight action not tracked.");
        var result = new CampaignActionResult(firstId, CampaignActionResult.Status.SUCCESS, 5);
        require(!ClientCampaignState.receiveResult(otherConnection, result), "Another connection supplied an action result.");
        require(ClientCampaignState.receiveResult(connection, result), "Pending action result was lost.");
        require(!ClientCampaignState.receiveResult(connection, result), "Duplicate action result was accepted.");
        require(!ClientCampaignState.receiveResult(connection, new CampaignActionResult(UUID.randomUUID(), CampaignActionResult.Status.SUCCESS, 5)), "Unsolicited action result was accepted.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_REVISION, "Success unlocked actions before the updated snapshot.");
        require(!ClientCampaignState.registerRequest(secondId), "Second action accepted before the committed revision.");
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(2, view)), "Same-revision refresh was rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_REVISION, "Presentation refresh incorrectly satisfied a mutation.");
        var updated = revision(view, 5);
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(3, updated)), "Committed snapshot was rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Committed snapshot did not unlock actions.");
        require(!ClientCampaignState.receive(connection, new PlayerCampaignPayload(4, view)), "Higher delivery sequence rolled back player revision.");
        require(ClientCampaignState.snapshot().orElseThrow().view().playerRevision() == 5, "Revision rollback changed the cached state.");

        // Snapshot arrives before the result, including a newer unrelated progress revision.
        require(ClientCampaignState.registerRequest(secondId), "Second action was not registered.");
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(5, revision(view, 7))), "Newer snapshot rejected.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_RESULT, "Snapshot released an unacknowledged request.");
        require(!ClientCampaignState.receiveResult(connection, result), "Delayed first result affected the second request.");
        require(ClientCampaignState.receiveResult(connection, new CampaignActionResult(secondId, CampaignActionResult.Status.SUCCESS, 6)), "Earlier committed result did not correlate.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Already newer snapshot did not satisfy the result.");

        // Rejected stale request still waits for the server revision; normal denial does not.
        require(ClientCampaignState.registerRequest(thirdId), "Third action was not registered.");
        require(ClientCampaignState.receiveResult(connection, new CampaignActionResult(thirdId, CampaignActionResult.Status.STALE_STATE, 8)), "Stale request result lost.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_REVISION, "Stale request allowed retry against old state.");
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(6, revision(view, 9))), "Fresh replacement snapshot rejected.");
        UUID denialId = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(denialId), "Action not allowed after stale-state recovery.");
        require(ClientCampaignState.receiveResult(connection, new CampaignActionResult(denialId, CampaignActionResult.Status.NOT_EARNED, 9)), "Normal denial was lost.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Unchanged-revision denial blocked future requests.");

        UUID cancelled = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(cancelled), "Cancellation fixture not registered.");
        ClientCampaignState.cancelRequest(UUID.randomUUID());
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.WAITING_FOR_RESULT, "Unrelated cancellation released the active request.");
        ClientCampaignState.cancelRequest(cancelled);
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.READY, "Failed send did not release its own request.");
        require(!ClientCampaignState.receiveResult(connection, new CampaignActionResult(cancelled, CampaignActionResult.Status.SUCCESS, 10)), "Cancelled request result was accepted.");

        UUID wrongSession = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(wrongSession), "Wrong-session fixture not registered.");
        require(ClientCampaignState.receiveResult(connection, new CampaignActionResult(wrongSession, CampaignActionResult.Status.WRONG_SESSION, 0)), "Wrong-session result was lost.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.RECONNECT_REQUIRED && ClientCampaignState.snapshot().isEmpty(), "Wrong session retained stale state.");
        require(!ClientCampaignState.receive(connection, new PlayerCampaignPayload(7, revision(view, 10))), "Invalidated connection accepted another snapshot.");
        require(!ClientCampaignState.registerRequest(UUID.randomUUID()), "Invalidated connection allowed actions.");

        ClientCampaignState.connected(otherConnection);
        require(ClientCampaignState.lastResult().isEmpty(), "Reconnect retained an old action result.");
        require(!ClientCampaignState.receiveResult(otherConnection, new CampaignActionResult(wrongSession, CampaignActionResult.Status.SUCCESS, 10)), "Reconnect retained old pending actions.");
        require(!ClientCampaignState.receive(connection, new PlayerCampaignPayload(99, revision(view, 99))), "Old connection updated a new session.");
        var freshSession = new PlayerCampaignView(UUID.randomUUID(), 1, true, false, view.activeQuest(), view.history(), view.rewards());
        require(ClientCampaignState.receive(otherConnection, new PlayerCampaignPayload(1, freshSession)), "New session did not reset the revision baseline.");
        UUID inconsistent = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(inconsistent), "New connection could not register request.");
        require(ClientCampaignState.receiveResult(otherConnection, new CampaignActionResult(inconsistent, CampaignActionResult.Status.SUCCESS, 1)), "Inconsistent response was not handled.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.RECONNECT_REQUIRED, "Successful mutation without revision advance was accepted as consistent.");
        ClientCampaignState.disconnected(otherConnection);
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.DISCONNECTED && ClientCampaignState.snapshot().isEmpty() && ClientCampaignState.lastResult().isEmpty(), "Disconnect retained client data.");

        ClientCampaignState.connected(connection);
        require(ClientCampaignState.receive(connection, new PlayerCampaignPayload(1, revision(view, 4))), "Reconnect failed after inconsistency.");
        UUID unavailable = UUID.randomUUID();
        require(ClientCampaignState.registerRequest(unavailable), "Unavailable fixture not registered.");
        require(ClientCampaignState.receiveResult(connection, new CampaignActionResult(unavailable, CampaignActionResult.Status.REJECTED, -1)), "Runtime-unavailable result was not handled.");
        require(ClientCampaignState.actionState() == ClientCampaignState.ActionState.RECONNECT_REQUIRED, "Unavailable runtime retained usable client state.");
        ClientCampaignState.disconnected(connection);
    }

    private static PlayerCampaignView revision(PlayerCampaignView view, long revision)
    {
        return new PlayerCampaignView(view.sessionId(), revision, view.initialized(), view.campaignComplete(), view.activeQuest(), view.history(), view.rewards());
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
