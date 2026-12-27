package com.TheAgeOfMachinery.create;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Runs with the JDK alone; no Minecraft bootstrap or additional testing dependency.
public final class ProcessingOperationLedgerRegression
{
    public static void main(String[] arguments)
    {
        UUID installation = UUID.randomUUID();
        UUID operation = UUID.randomUUID();
        ProcessingOperationLedger ledger = new ProcessingOperationLedger(16);

        require(ledger.remember(installation, operation, "minecraft:sand"), "First output was lost.");
        require(ledger.remember(installation, operation, "minecraft:flint"), "Byproduct from the same operation was lost.");
        require(!ledger.remember(installation, operation, "minecraft:sand"), "Replayed primary output was credited twice.");
        require(!ledger.remember(installation, operation, "minecraft:flint"), "Replayed byproduct was credited twice.");
        require(ledger.remember(installation, UUID.randomUUID(), "minecraft:sand"), "A second real cycle was rejected.");
        require(ledger.remember(UUID.randomUUID(), operation, "minecraft:sand"), "Separate installation was rejected.");
        require(new ProcessingOperationLedger(16).remember(installation, operation, "minecraft:sand"), "Separate server ledger was contaminated.");

        ProcessingOperationLedger bounded = new ProcessingOperationLedger(2);
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        bounded.remember(installation, operation, "minecraft:sand");
        bounded.remember(installation, second, "minecraft:sand");
        require(!bounded.remember(installation, operation, "minecraft:sand"), "Replay was accepted before eviction.");
        bounded.remember(installation, third, "minecraft:sand");
        require(!bounded.remember(installation, second, "minecraft:sand"), "Recent operation was evicted.");
        require(bounded.remember(installation, operation, "minecraft:sand"), "Oldest entry was not evicted at the bound.");

        try
        {
            new ProcessingOperationLedger(0);
            throw new AssertionError("Zero ledger capacity was accepted.");
        }
        catch (IllegalArgumentException expected)
        {
            // Expected validation.
        }

        verifyAcceptedOutputScope();
        verifyTransferQuantities();
        verifyFluidPath();

        System.out.println("Processing operation regressions passed: byproducts, replay, cycles, installations, server isolation, bounded eviction and exact destination commitment, arm transfer quantities and bounded fluid paths.");
    }

    private static void verifyFluidPath()
    {
        Map<String, FluidPathTrace.Hop<String>> graph = Map.of(
            "destination", new FluidPathTrace.Hop<>("pump", false),
            "pump", new FluidPathTrace.Hop<>("source", false),
            "source", new FluidPathTrace.Hop<>(null, true),
            "branch", new FluidPathTrace.Hop<>("pump", false),
            "unrelated", new FluidPathTrace.Hop<>(null, true),
            "cycle", new FluidPathTrace.Hop<>("cycle", false)
        );

        require(FluidPathTrace.trace("destination", 8, graph::get).equals(List.of("destination", "pump", "source")), "Valid pump route was lost.");
        require(FluidPathTrace.trace("branch", 8, graph::get).equals(List.of("branch", "pump", "source")), "Independent branch route was lost.");
        require(!FluidPathTrace.trace("destination", 8, graph::get).contains("unrelated"), "Unrelated branch included in path.");
        require(FluidPathTrace.trace("ambiguous", 8, graph::get).isEmpty(), "Unresolved path credited.");
        require(FluidPathTrace.trace("cycle", 8, graph::get).isEmpty(), "Cycle credited.");
        require(FluidPathTrace.trace("destination", 2, graph::get).isEmpty(), "Truncated trace credited.");

        ProcessingCommitScope<Object, String> scope = new ProcessingCommitScope<>();
        Object token = new Object();
        List<Map<String, Integer>> results = new ArrayList<>();
        String outcome = scope.observeResult(true, () ->
        {
            scope.expect(token);
            scope.accept(token, Map.of("cake", 2));
            return "HOLD";
        }, results::add);
        require(outcome.equals("HOLD") && results.equals(List.of(Map.of("cake", 2))), "Spout result/scope changed the original operation.");
    }

    private static void verifyTransferQuantities()
    {
        require(TransferQuantity.accepted(8, 0, false) == 8, "Full delivery lost.");
        require(TransferQuantity.accepted(8, 5, true) == 3, "Partial delivery miscounted.");
        require(TransferQuantity.accepted(5, 0, false) == 5, "Remaining delivery miscounted.");
        require(TransferQuantity.accepted(8, 8, true) == 0, "Rejected deposit credited.");
        require(TransferQuantity.accepted(0, 0, true) == 0, "Empty claw credited.");
        require(TransferQuantity.accepted(8, 2, false) == 0, "Ambiguous changed remainder credited.");
        require(TransferQuantity.accepted(8, 9, true) == 0, "Growing remainder credited.");
        require(TransferQuantity.accepted(8, -1, true) == 0, "Invalid negative remainder credited.");
    }

    private static void verifyAcceptedOutputScope()
    {
        ProcessingCommitScope<Object, String> scope = new ProcessingCommitScope<>();
        Object proposed = new Object();
        Object unrelated = new Object();
        List<Map<String, Integer>> committed = new ArrayList<>();

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.accept(unrelated, Map.of("precision", 1));
        }, committed::add);
        require(committed.isEmpty(), "An unrelated or unaccepted result was credited.");

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.accept(proposed, Map.of("shaft", 6, "byproduct", 2));
            scope.exclude(unrelated, "shaft", 6);
            scope.exclude(proposed, "shaft", 2);
            scope.exclude(proposed, "byproduct", 2);
        }, committed::add);
        require(committed.equals(List.of(Map.of("shaft", 4))), "Retained quantities were not exact.");

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.accept(proposed, Map.of("shaft", 6));
            scope.accept(proposed, Map.of("shaft", 6));
        }, committed::add);
        require(committed.size() == 1, "Duplicate acceptance was credited.");

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.expect(unrelated);
            scope.accept(unrelated, Map.of("shaft", 1));
        }, committed::add);
        require(committed.size() == 1, "Ambiguous processing proposals were credited.");

        try
        {
            scope.observe(true, () ->
            {
                scope.expect(proposed);
                scope.accept(proposed, Map.of("precision", 1));
                throw new IllegalStateException("activation failed");
            }, committed::add);
            throw new AssertionError("Original exception swallowed.");
        }
        catch (IllegalStateException expected)
        {
            require(committed.size() == 1 && !scope.expects(proposed), "Failed operation leaked its observation.");
        }

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.observe(false, () ->
            {
                scope.expect(proposed);
                scope.accept(proposed, Map.of("wrong", 1));
            }, committed::add);
            scope.observe(true, () ->
            {
                scope.expect(unrelated);
                scope.accept(unrelated, Map.of("inner", 2));
            }, committed::add);
            require(scope.expects(proposed), "Nested operation did not restore its caller.");
            scope.accept(proposed, Map.of("outer", 1));
        }, committed::add);
        require(committed.equals(List.of(Map.of("shaft", 4), Map.of("inner", 2), Map.of("outer", 1))), "Nested or disabled operation leaked credit.");

        scope.accept(proposed, Map.of("late", 1));
        require(!scope.expects(proposed) && committed.size() == 3, "Late callback leaked credit.");

        scope.observe(true, () ->
        {
            scope.expect(proposed);
            scope.accept(proposed, Map.of("shaft", 1));
            scope.exclude(proposed, "shaft", 1);
        }, committed::add);
        require(committed.size() == 3, "Entirely rejected overflow was credited.");
    }

    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }
}
