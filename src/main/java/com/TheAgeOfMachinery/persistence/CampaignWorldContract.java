package com.TheAgeOfMachinery.persistence;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/** A world-local structural lock independent of periodic Minecraft SavedData writes. */
public final class CampaignWorldContract
{
    public static final String DIRECTORY = "theageofmachinery_release";
    private static final String HEADER = "TAM-CAMPAIGN-CONTRACT-1\n";
    private static final String CONTRACT = "campaign.contract";
    private static final String RECEIPTS = "claim-intents";

    private CampaignWorldContract()
    {
    }

    public static Path bind(Path directory, String fingerprint, boolean hasLegacyProgress, boolean allowLegacyAdoption) throws IOException
    {
        Objects.requireNonNull(directory);
        if (!fingerprint.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("Invalid campaign fingerprint.");
        Path contract = directory.resolve(CONTRACT);
        Path receipts = directory.resolve(RECEIPTS);
        String expected = HEADER + fingerprint + "\n";

        if (!Files.notExists(contract))
        {
            if (Files.size(contract) != expected.getBytes(StandardCharsets.UTF_8).length) throw new IllegalStateException("Invalid campaign contract; restore the complete world backup: " + contract);
            if (!Files.readString(contract, StandardCharsets.UTF_8).equals(expected)) throw new IllegalStateException("Campaign structure differs from this world's locked campaign. Restore the original datapack or use an explicit migration. Contract: " + contract);
            if (!Files.isDirectory(receipts)) throw new IllegalStateException("Missing reward claim-intent directory; restore it from the same world backup: " + receipts);
            return receipts;
        }

        if (Files.isDirectory(receipts))
        {
            try (var entries = Files.list(receipts))
            {
                if (entries.findAny().isPresent()) throw new IllegalStateException("Claim intents exist but the campaign contract is missing. Restore the matching world backup: " + contract);
            }
        }

        if (hasLegacyProgress && !allowLegacyAdoption) throw new IllegalStateException("This world has campaign progress without a structural contract. Back up the entire world, restore the original campaign datapack and explicitly enable theageofmachinery.adoptLegacyCampaign for one startup.");
        Files.createDirectories(directory);
        Files.createDirectories(receipts);

        try (FileChannel channel = FileChannel.open(contract, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE))
        {
            ByteBuffer buffer = ByteBuffer.wrap(expected.getBytes(StandardCharsets.UTF_8));
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }

        return receipts;
    }
}
