package com.TheAgeOfMachinery.sync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Objects;

public record CampaignActionPayload(CampaignActionRequest request) implements CustomPacketPayload
{
    public static final Type<CampaignActionPayload> TYPE = new Type<>(Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath("theageofmachinery", "campaign_action")));
    public static final StreamCodec<FriendlyByteBuf, CampaignActionPayload> CODEC = new StreamCodec<>()
    {
        @Override
        @Nonnull
        public CampaignActionPayload decode(@Nonnull FriendlyByteBuf buffer)
        {
            var requestId = buffer.readUUID();
            var sessionId = buffer.readUUID();
            var kind = buffer.readEnum(CampaignActionRequest.Kind.class);
            String questId = buffer.readUtf(CampaignActionRequest.MAX_ID_LENGTH);
            String rewardId = kind == CampaignActionRequest.Kind.CLAIM ? buffer.readUtf(CampaignActionRequest.MAX_ID_LENGTH) : "";
            if (buffer.isReadable()) throw new IllegalArgumentException("Unexpected campaign action fields.");
            return new CampaignActionPayload(new CampaignActionRequest(requestId, sessionId, kind, questId, rewardId));
        }

        @Override
        public void encode(@Nonnull FriendlyByteBuf buffer, @Nonnull CampaignActionPayload payload)
        {
            var request = payload.request();
            buffer.writeUUID(Objects.requireNonNull(request.requestId()));
            buffer.writeUUID(Objects.requireNonNull(request.sessionId()));
            buffer.writeEnum(Objects.requireNonNull(request.kind()));
            buffer.writeUtf(Objects.requireNonNull(request.questId()), CampaignActionRequest.MAX_ID_LENGTH);
            if (request.kind() == CampaignActionRequest.Kind.CLAIM) buffer.writeUtf(Objects.requireNonNull(request.rewardId()), CampaignActionRequest.MAX_ID_LENGTH);
        }
    };

    public CampaignActionPayload
    {
        Objects.requireNonNull(request);
    }

    @Override
    @Nonnull
    public Type<CampaignActionPayload> type()
    {
        return Objects.requireNonNull(TYPE);
    }
}
