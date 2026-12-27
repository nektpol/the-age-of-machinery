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

        FriendlyByteBuf buffer = new FriendlyByteBuf(Objects.requireNonNull(Unpooled.buffer()));
        try
        {
            CampaignActionPayload.CODEC.encode(buffer, advance);
            require(advance.equals(CampaignActionPayload.CODEC.decode(buffer)), "Advance request changed during serialization.");
            buffer.clear();
            CampaignActionPayload.CODEC.encode(buffer, claim);
            require(claim.equals(CampaignActionPayload.CODEC.decode(buffer)), "Claim request changed during serialization.");

            for (CampaignActionResult.Status status : CampaignActionResult.Status.values())
            {
                buffer.clear();
                var result = new CampaignActionResult(requestId, status);
                CampaignActionResult.CODEC.encode(buffer, result);
                require(result.equals(CampaignActionResult.CODEC.decode(buffer)), "Action result changed during serialization.");
            }
        }
        finally
        {
            buffer.release();
        }

        var fields = Arrays.stream(CampaignActionPayload.class.getRecordComponents()).map(component -> component.getName()).collect(Collectors.toSet());
        require(fields.equals(java.util.Set.of("requestId", "sessionId", "expectedRevision", "action", "questId", "rewardId")), "Action wire format unexpectedly contains authority fields.");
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

        Object connection = new Object();
        Object otherConnection = new Object();
        ClientCampaignState.connected(connection);
        ClientCampaignState.receive(connection, new PlayerCampaignPayload(1, view));
        ClientCampaignState.registerRequest(requestId);
        var result = new CampaignActionResult(requestId, CampaignActionResult.Status.SUCCESS);
        require(!ClientCampaignState.receiveResult(otherConnection, result), "Another connection supplied an action result.");
        require(ClientCampaignState.receiveResult(connection, result), "Pending action result was lost.");
        require(!ClientCampaignState.receiveResult(connection, result), "Duplicate action result was accepted.");
        require(!ClientCampaignState.receiveResult(connection, new CampaignActionResult(UUID.randomUUID(), CampaignActionResult.Status.SUCCESS)), "Unsolicited action result was accepted.");
        ClientCampaignState.registerRequest(claim.requestId());
        ClientCampaignState.connected(otherConnection);
        require(ClientCampaignState.lastResult().isEmpty(), "Reconnect retained an old action result.");
        require(!ClientCampaignState.receiveResult(otherConnection, new CampaignActionResult(claim.requestId(), CampaignActionResult.Status.SUCCESS)), "Reconnect retained old pending actions.");
        ClientCampaignState.disconnected(otherConnection);

        System.out.println("PASS: action/result codecs, fixed authority-free request fields, session/revision/quest guards, replay/body/reentrancy/exception guards, rate limits and connection-bound result correlation.");
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
