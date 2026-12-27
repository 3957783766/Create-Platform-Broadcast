package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BroadcastS2CPayload(
        String text,
        int volume,
        double speed,
        boolean playStart,
        boolean playEnd) implements CustomPacketPayload {

    public static final Type<BroadcastS2CPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "broadcast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BroadcastS2CPayload> STREAM_CODEC =
            StreamCodec.of(BroadcastS2CPayload::encode, BroadcastS2CPayload::decode);

    public BroadcastS2CPayload {
        text = SpeakerConfig.sanitizeText(text);
        volume = SpeakerConfig.clampVolume(volume);
        speed = SpeakerConfig.clampSpeed(speed);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, BroadcastS2CPayload payload) {
        buf.writeUtf(payload.text(), SpeakerConfig.MAX_TEXT_LENGTH);
        buf.writeVarInt(payload.volume());
        buf.writeDouble(payload.speed());
        buf.writeBoolean(payload.playStart());
        buf.writeBoolean(payload.playEnd());
    }

    private static BroadcastS2CPayload decode(RegistryFriendlyByteBuf buf) {
        return new BroadcastS2CPayload(
                buf.readUtf(SpeakerConfig.MAX_TEXT_LENGTH),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readBoolean(),
                buf.readBoolean());
    }
}
