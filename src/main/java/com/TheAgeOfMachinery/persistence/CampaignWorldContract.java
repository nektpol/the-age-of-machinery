package com.TheAgeOfMachinery.persistence;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** A world-local structural lock independent of periodic Minecraft SavedData writes. */
public final class CampaignWorldContract
{
    public static final String DIRECTORY = "theageofmachinery_release";
    private static final String HEADER = "TAM-CAMPAIGN-CONTRACT-1\n";
    private static final String EXTENDED_HEADER = "TAM-CAMPAIGN-CONTRACT-2\n";
    private static final String CONTRACT = "campaign.contract";
    private static final String RECEIPTS = "claim-intents";

    private CampaignWorldContract()
    {
    }

    /** A validated startup plan. No contract or claim-intent files are modified until commit. */
    public record Binding(Path directory, String original, String updated, int lockedQuestCount, Set<Integer> earlierCompletedPrefixes)
    {
        public Binding
        {
            earlierCompletedPrefixes = Set.copyOf(earlierCompletedPrefixes);
        }

        public Path commit() throws IOException
        {
            Path contract = directory.resolve(CONTRACT);
            Path receipts = directory.resolve(RECEIPTS);

            if (original == null)
            {
                checkMissingContract(receipts, contract);
                Files.createDirectories(directory);
                Files.createDirectories(receipts);
                writeForced(contract, updated, StandardOpenOption.CREATE_NEW);
            }
            else
            {
                if (!Files.isDirectory(receipts) || !Files.readString(contract, StandardCharsets.UTF_8).equals(original)) throw new IllegalStateException("Campaign contract or claim-intent directory changed during startup: " + contract);
                if (!original.equals(updated))
                {
                    Path temporary = Files.createTempFile(directory, "campaign-contract-", ".tmp");

                    try
                    {
                        writeForced(temporary, updated, StandardOpenOption.TRUNCATE_EXISTING);
                        Files.move(temporary, contract, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    }
                    finally
                    {
                        Files.deleteIfExists(temporary);
                    }
                }
            }

            return receipts;
        }
    }

    public static Path bind(Path directory, String fingerprint, boolean hasLegacyProgress, boolean allowLegacyAdoption) throws IOException
    {
        return prepare(directory, List.of(fingerprint), hasLegacyProgress, allowLegacyAdoption, false).commit();
    }

    /** Prefix fingerprints are ordered by quest count, starting with the first single quest. */
    public static Binding prepare(Path directory, List<String> prefixes, boolean hasLegacyProgress, boolean allowLegacyAdoption, boolean allowAppend) throws IOException
    {
        Objects.requireNonNull(directory);
        prefixes = List.copyOf(prefixes);
        if (prefixes.isEmpty() || prefixes.stream().anyMatch(hash -> !hash.matches("[0-9a-f]{64}")) || new HashSet<>(prefixes).size() != prefixes.size()) throw new IllegalArgumentException("Invalid campaign prefix fingerprints.");

        Path contract = directory.resolve(CONTRACT);
        Path receipts = directory.resolve(RECEIPTS);
        String current = prefixes.getLast();

        if (Files.notExists(contract))
        {
            checkMissingContract(receipts, contract);
            if (hasLegacyProgress && !allowLegacyAdoption) throw new IllegalStateException("This world has campaign progress without a structural contract. Back up the entire world, restore the original campaign datapack and explicitly enable theageofmachinery.adoptLegacyCampaign for one startup.");
            return new Binding(directory, null, HEADER + current + "\n", prefixes.size(), Set.of());
        }

        if (!Files.isDirectory(receipts)) throw new IllegalStateException("Missing reward claim-intent directory; restore it from the same world backup: " + receipts);
        if (Files.size(contract) > EXTENDED_HEADER.length() + 65L * prefixes.size()) throw incompatible(contract);

        String original = Files.readString(contract, StandardCharsets.UTF_8);
        List<String> lineage;

        if (original.startsWith(HEADER)) lineage = List.of(original.substring(HEADER.length()).stripTrailing());
        else if (original.startsWith(EXTENDED_HEADER)) lineage = original.substring(EXTENDED_HEADER.length()).lines().toList();
        else throw incompatible(contract);

        // Require exact canonical bytes and a strictly increasing sequence of matching prefixes.
        String header = original.startsWith(HEADER) ? HEADER : EXTENDED_HEADER;
        if (lineage.isEmpty() || !original.equals(header + String.join("\n", lineage) + "\n") || (header.equals(HEADER) && lineage.size() != 1) || (header.equals(EXTENDED_HEADER) && lineage.size() < 2)) throw incompatible(contract);

        Set<Integer> earlier = new HashSet<>();
        int count = 0;

        for (String hash : lineage)
        {
            int length = prefixes.indexOf(hash) + 1;
            if (length <= count) throw incompatible(contract);
            if (count > 0) earlier.add(count);
            count = length;
        }

        if (count == prefixes.size()) return new Binding(directory, original, original, count, earlier);
        if (!allowAppend) throw new IllegalStateException("Campaign has new quests appended. Back up the entire world and explicitly enable theageofmachinery.appendCampaign for one startup. Contract: " + contract);

        List<String> extended = new ArrayList<>(lineage);
        extended.add(current);
        return new Binding(directory, original, EXTENDED_HEADER + String.join("\n", extended) + "\n", count, earlier);
    }

    private static void checkMissingContract(Path receipts, Path contract) throws IOException
    {
        if (Files.isDirectory(receipts))
        {
            try (var entries = Files.list(receipts))
            {
                if (entries.findAny().isPresent()) throw new IllegalStateException("Claim intents exist but the campaign contract is missing. Restore the matching world backup: " + contract);
            }
        }
    }

    private static IllegalStateException incompatible(Path contract)
    {
        return new IllegalStateException("Campaign structure differs from this world's locked campaign, or the contract is invalid. Restore the original datapack or use an explicit migration. Contract: " + contract);
    }

    private static void writeForced(Path file, String text, StandardOpenOption option) throws IOException
    {
        try (FileChannel channel = FileChannel.open(file, option, StandardOpenOption.WRITE))
        {
            ByteBuffer buffer = ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8));
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }
}
