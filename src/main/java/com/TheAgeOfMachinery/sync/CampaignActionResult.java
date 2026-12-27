package com.TheAgeOfMachinery.sync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Objects;
import java.util.UUID;

public record CampaignActionResult(UUID requestId, Status status, long playerRevision) implements CustomPacketPayload
{
    public enum Status
    {
        SUCCESS,
        STALE_STATE,
        WRONG_SESSION,
        NO_ACTIVE_QUEST,
        MAIN_OBJECTIVES_INCOMPLETE,
        NOT_EARNED,
        ALREADY_CLAIMED,
        DELIVERY_FAILED,
        IN_PROGRESS,
        INVALID_REQUEST,
        TOO_MANY_REQUESTS,
        REJECTED,
        HINT_REVEALED,
        REVIEW_REQUIRED
    }

    public static final Type<CampaignActionResult> TYPE = new Type<>(Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "campaign_action_result")));
    public static final StreamCodec<FriendlyByteBuf, CampaignActionResult> CODEC = new StreamCodec<>()
    {
        @Override
        @Nonnull
        public CampaignActionResult decode(@Nonnull FriendlyByteBuf buffer)
        {
            return new CampaignActionResult(buffer.readUUID(), buffer.readEnum(Status.class), buffer.readVarLong());
        }

        @Override
        public void encode(@Nonnull FriendlyByteBuf buffer, @Nonnull CampaignActionResult result)
        {
            buffer.writeUUID(Objects.requireNonNull(result.requestId()));
            buffer.writeEnum(Objects.requireNonNull(result.status()));
            buffer.writeVarLong(result.playerRevision());
        }
    };

    public CampaignActionResult
    {
        Objects.requireNonNull(requestId);
        Objects.requireNonNull(status);
        if (playerRevision < -1 || (playerRevision == -1 && status != Status.REJECTED)) throw new IllegalArgumentException("Invalid action result revision.");
    }

    @Override
    @Nonnull
    public Type<CampaignActionResult> type()
    {
        return Objects.requireNonNull(TYPE);
    }
}
