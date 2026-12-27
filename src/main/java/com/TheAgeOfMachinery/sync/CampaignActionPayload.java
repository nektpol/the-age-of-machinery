package com.TheAgeOfMachinery.sync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Objects;
import java.util.UUID;

// requestId identifies an operation, never a player. The server obtains the player from the connection.
public record CampaignActionPayload(UUID requestId, UUID sessionId, long expectedRevision, Action action, String questId, String rewardId, String objectiveId, int hintLevel) implements CustomPacketPayload
{
    public enum Action
    {
        ADVANCE,
        CLAIM,
        REVEAL_HINT
    }

    public static final Type<CampaignActionPayload> TYPE = new Type<>(Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "campaign_action")));
    public static final StreamCodec<FriendlyByteBuf, CampaignActionPayload> CODEC = new StreamCodec<>()
    {
        @Override
        @Nonnull
        public CampaignActionPayload decode(@Nonnull FriendlyByteBuf buffer)
        {
            return new CampaignActionPayload(buffer.readUUID(), buffer.readUUID(), buffer.readVarLong(), buffer.readEnum(Action.class), buffer.readUtf(512), buffer.readUtf(512), buffer.readUtf(512), buffer.readVarInt());
        }

        @Override
        public void encode(@Nonnull FriendlyByteBuf buffer, @Nonnull CampaignActionPayload payload)
        {
            buffer.writeUUID(Objects.requireNonNull(payload.requestId()));
            buffer.writeUUID(Objects.requireNonNull(payload.sessionId()));
            buffer.writeVarLong(payload.expectedRevision());
            buffer.writeEnum(Objects.requireNonNull(payload.action()));
            buffer.writeUtf(Objects.requireNonNull(payload.questId()), 512);
            buffer.writeUtf(Objects.requireNonNull(payload.rewardId()), 512);
            buffer.writeUtf(Objects.requireNonNull(payload.objectiveId()), 512);
            buffer.writeVarInt(payload.hintLevel());
        }
    };

    public CampaignActionPayload
    {
        Objects.requireNonNull(requestId);
        Objects.requireNonNull(sessionId);
        Objects.requireNonNull(action);
        Objects.requireNonNull(questId);
        Objects.requireNonNull(rewardId);
        Objects.requireNonNull(objectiveId);
        if (expectedRevision < 0) throw new IllegalArgumentException("Expected revision cannot be negative.");
        if (questId.isBlank() || questId.length() > 512 || rewardId.length() > 512) throw new IllegalArgumentException("Invalid action identifiers.");
        if (action == Action.ADVANCE && !rewardId.isEmpty()) throw new IllegalArgumentException("Advance requests cannot select rewards.");
        if (action == Action.CLAIM && rewardId.isBlank()) throw new IllegalArgumentException("Claim requests require a reward ID.");
        if (action == Action.REVEAL_HINT)
        {
            if (!rewardId.isEmpty() || objectiveId.isBlank() || objectiveId.length() > 512 || hintLevel < 1 || hintLevel > 3) throw new IllegalArgumentException("Invalid hint request.");
        }
        else if (!objectiveId.isEmpty() || hintLevel != 0) throw new IllegalArgumentException("Only hint requests may select a hint.");
    }

    public CampaignActionPayload(UUID requestId, UUID sessionId, long expectedRevision, Action action, String questId, String rewardId)
    {
        this(requestId, sessionId, expectedRevision, action, questId, rewardId, "", 0);
    }

    @Override
    @Nonnull
    public Type<CampaignActionPayload> type()
    {
        return Objects.requireNonNull(TYPE);
    }
}
