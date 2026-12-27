package com.TheAgeOfMachinery.persistence;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Durable, conservative write-ahead intents for real delivery. A retained intent
 * prevents repeating side effects if the campaign save rolls back. It is not a
 * transaction with Minecraft's player file.
 */
public final class RewardClaimJournal
{
    public record Key(UUID playerId, String questId, String rewardId)
    {
        public Key
        {
            Objects.requireNonNull(playerId);
            if (!Objects.requireNonNull(questId).matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !Objects.requireNonNull(rewardId).matches("[a-z0-9_./-]+")) throw new IllegalArgumentException("Invalid reward claim identity.");
        }

        private String contents()
        {
            return "TAM-CLAIM-INTENT-1\n" + playerId + "\n" + questId + "\n" + rewardId + "\n";
        }
    }

    public static final class ReviewRequired extends RuntimeException
    {
        public ReviewRequired(String message, Throwable cause)
        {
            super(message, cause);
        }
    }

    private final Path directory;

    public RewardClaimJournal(Path directory)
    {
        this.directory = Objects.requireNonNull(directory);
        if (!Files.isDirectory(directory)) throw new IllegalStateException("Missing reward claim-intent directory: " + directory);
    }

    /** Writes and forces the intent before calling delivery. Only a known no-op clears it automatically. */
    public boolean deliver(Key key, BooleanSupplier delivery)
    {
        Objects.requireNonNull(delivery);
        Path path = file(key);

        try
        {
            requireDirectory();

            try (FileChannel channel = FileChannel.open(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE))
            {
                ByteBuffer contents = ByteBuffer.wrap(key.contents().getBytes(StandardCharsets.UTF_8));
                while (contents.hasRemaining()) channel.write(contents);
                channel.force(true);
            }
        }
        catch (FileAlreadyExistsException exception)
        {
            throw review(key, "A prior claim intent exists. Confirm delivery before retrying.", exception);
        }
        catch (IOException exception)
        {
            throw review(key, "Could not durably record claim intent; no delivery attempted.", exception);
        }

        boolean delivered;

        try
        {
            delivered = delivery.getAsBoolean();
        }
        catch (RuntimeException exception)
        {
            throw review(key, "Delivery outcome is uncertain; automatic retry blocked.", exception);
        }

        if (!delivered)
        {
            try
            {
                clearVerified(key);
            }
            catch (IOException exception)
            {
                throw review(key, "Could not clear the refused claim intent.", exception);
            }
        }

        // Successful intents are retained even after a normal save, as an anti-replay receipt.
        return delivered;
    }

    public boolean hasIntent(Key key)
    {
        return !Files.notExists(file(key));
    }

    public void verifyIntent(Key key) throws IOException
    {
        requireDirectory();
        Path path = file(key);
        byte[] expected = key.contents().getBytes(StandardCharsets.UTF_8);
        if (Files.size(path) != expected.length || !Files.readString(path, StandardCharsets.UTF_8).equals(key.contents())) throw new IOException("Claim intent is invalid or incomplete: " + path + ". Restore/review it manually; refusing to clear.");
    }

    /** Called only after a known no-op or an explicitly verified administrator decision. */
    public void clearVerified(Key key) throws IOException
    {
        verifyIntent(key);
        Files.delete(file(key));
    }

    private void requireDirectory() throws IOException
    {
        if (!Files.isDirectory(directory)) throw new IOException("Claim-intent directory missing: " + directory);
    }

    private Path file(Key key)
    {
        Objects.requireNonNull(key);

        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.contents().getBytes(StandardCharsets.UTF_8));
            return directory.resolve(HexFormat.of().formatHex(hash) + ".intent");
        }
        catch (NoSuchAlgorithmException exception)
        {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private static ReviewRequired review(Key key, String reason, Throwable cause)
    {
        return new ReviewRequired(key.playerId() + " " + key.questId() + "/" + key.rewardId() + ": " + reason, cause);
    }
}
