package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record SaveSpeakerConfigC2SPayload(
        BlockPos pos,
        SpeakerConfig config) implements CustomPacketPayload {

    public static final Type<SaveSpeakerConfigC2SPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "save_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveSpeakerConfigC2SPayload> STREAM_CODEC =
            StreamCodec.of(SaveSpeakerConfigC2SPayload::encode, SaveSpeakerConfigC2SPayload::decode);

    public SaveSpeakerConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SaveSpeakerConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        SpeakerConfig.STREAM_CODEC.encode(buf, payload.config());
    }

    private static SaveSpeakerConfigC2SPayload decode(RegistryFriendlyByteBuf buf) {
        return new SaveSpeakerConfigC2SPayload(buf.readBlockPos(), SpeakerConfig.STREAM_CODEC.decode(buf));
    }
}
