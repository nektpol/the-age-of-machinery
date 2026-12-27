package com.TheAgeOfMachinery.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Exercises real on-disk contract and intent files across independent reopen operations. */
public final class ReleaseStorageRegression
{
    public static void main(String[] args) throws IOException
    {
        Path temp = Files.createTempDirectory("tam-release-regression");

        try
        {
            String fingerprint = "a".repeat(64);
            Path world = temp.resolve("world");
            Path receipts = CampaignWorldContract.bind(world, fingerprint, false, false);
            check(CampaignWorldContract.bind(world, fingerprint, true, false).equals(receipts), "reopen matching contract");
            reject(() -> CampaignWorldContract.bind(world, "b".repeat(64), true, true));
            Path legacy = temp.resolve("legacy");
            reject(() -> CampaignWorldContract.bind(legacy, fingerprint, true, false));
            check(!Files.exists(legacy), "no files created when adoption refused");
            CampaignWorldContract.bind(legacy, fingerprint, true, true);
            CampaignWorldContract.bind(legacy, fingerprint, true, false);

            UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
            RewardClaimJournal.Key refused = new RewardClaimJournal.Key(alice, "tam:quest", "refused");
            RewardClaimJournal.Key success = new RewardClaimJournal.Key(alice, "tam:quest", "success");
            RewardClaimJournal.Key other = new RewardClaimJournal.Key(bob, "tam:quest", "success");
            RewardClaimJournal.Key uncertain = new RewardClaimJournal.Key(alice, "tam:quest", "uncertain");
            RewardClaimJournal journal = new RewardClaimJournal(receipts);
            AtomicInteger effects = new AtomicInteger();

            check(!journal.deliver(refused, () -> false) && !journal.hasIntent(refused), "known no-op releases intent");
            check(journal.deliver(refused, () -> effects.incrementAndGet() > 0), "refused reward can retry");
            check(journal.deliver(success, () -> {
                check(journal.hasIntent(success), "intent exists before side effects");
                effects.incrementAndGet();
                return true;
            }), "successful delivery");
            RewardClaimJournal reopened = new RewardClaimJournal(receipts);
            reject(() -> reopened.deliver(success, () -> effects.incrementAndGet() > 0));
            check(effects.get() == 2, "rolled-back entitlement cannot repeat delivery");
            check(reopened.deliver(other, () -> effects.incrementAndGet() > 0), "separate player entitlement");
            reject(() -> reopened.deliver(uncertain, () -> {
                effects.incrementAndGet();
                throw new IllegalStateException("Injected delivery failure after side effect");
            }));
            RewardClaimJournal afterFailure = new RewardClaimJournal(receipts);
            reject(() -> afterFailure.deliver(uncertain, () -> effects.incrementAndGet() > 0));
            check(effects.get() == 4 && afterFailure.hasIntent(uncertain), "uncertain delivery quarantined across reopen");
            afterFailure.verifyIntent(uncertain);
            // Simulate an explicit administrator decision after independent delivery verification.
            afterFailure.clearVerified(uncertain);
            check(!afterFailure.hasIntent(uncertain), "verified manual retry release");
            Files.delete(world.resolve("campaign.contract"));
            reject(() -> CampaignWorldContract.bind(world, fingerprint, false, true));

            Path isolated = CampaignWorldContract.bind(temp.resolve("isolated"), fingerprint, false, false);
            RewardClaimJournal ioFailure = new RewardClaimJournal(isolated);
            Files.delete(isolated);
            reject(() -> ioFailure.deliver(success, () -> effects.incrementAndGet() > 0));
            check(effects.get() == 4, "unwritable/missing intent storage never delivers");
            reject(() -> CampaignWorldContract.bind(temp.resolve("isolated"), fingerprint, true, true));
            Path corrupted = CampaignWorldContract.bind(temp.resolve("corrupted"), fingerprint, false, false);
            RewardClaimJournal corruptedJournal = new RewardClaimJournal(corrupted);
            corruptedJournal.deliver(success, () -> true);

            try (var paths = Files.list(corrupted))
            {
                Files.writeString(paths.findFirst().orElseThrow(), "partial-intent");
            }

            reject(() -> corruptedJournal.deliver(success, () -> effects.incrementAndGet() > 0));
            reject(() -> corruptedJournal.clearVerified(success));
            check(effects.get() == 4, "malformed intent blocks delivery and unsafe clearing");

            System.out.println("PASS: real filesystem contract lock, explicit legacy adoption, durable claim intents, refused retry, crash/reopen replay protection, recovery and corrupt storage rejection.");
        }
        finally
        {
            try (var paths = Files.walk(temp))
            {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private interface CheckedAction
    {
        void run() throws IOException;
    }

    private static void reject(CheckedAction operation) throws IOException
    {
        try
        {
            operation.run();
        }
        catch (IOException | RuntimeException expected)
        {
            return;
        }

        throw new AssertionError("Unsafe operation was accepted.");
    }

    static void check(boolean valid, String message)
    {
        if (!valid) throw new AssertionError(message);
    }
}
