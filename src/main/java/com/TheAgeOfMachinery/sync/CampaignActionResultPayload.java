package com.TheAgeOfMachinery.sync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Objects;
import java.util.UUID;

public record CampaignActionResultPayload(UUID requestId, UUID sessionId, CampaignActionOutcome outcome) implements CustomPacketPayload
{
    public static final Type<CampaignActionResultPayload> TYPE = new Type<>(Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "campaign_action_result")));
    public static final StreamCodec<FriendlyByteBuf, CampaignActionResultPayload> CODEC = new StreamCodec<>()
    {
        @Override
        @Nonnull
        public CampaignActionResultPayload decode(@Nonnull FriendlyByteBuf buffer)
        {
            var result = new CampaignActionResultPayload(buffer.readUUID(), buffer.readUUID(), buffer.readEnum(CampaignActionOutcome.class));
            if (buffer.isReadable()) throw new IllegalArgumentException("Unexpected campaign action result fields.");
            return result;
        }

        @Override
        public void encode(@Nonnull FriendlyByteBuf buffer, @Nonnull CampaignActionResultPayload payload)
        {
            buffer.writeUUID(Objects.requireNonNull(payload.requestId()));
            buffer.writeUUID(Objects.requireNonNull(payload.sessionId()));
            buffer.writeEnum(Objects.requireNonNull(payload.outcome()));
        }
    };

    public CampaignActionResultPayload
    {
        Objects.requireNonNull(requestId);
        Objects.requireNonNull(sessionId);
        Objects.requireNonNull(outcome);
    }

    @Override
    @Nonnull
    public Type<CampaignActionResultPayload> type()
    {
        return Objects.requireNonNull(TYPE);
    }
}
