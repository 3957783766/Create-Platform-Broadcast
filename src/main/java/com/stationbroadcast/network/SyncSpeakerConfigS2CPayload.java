package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record SyncSpeakerConfigS2CPayload(
        BlockPos pos,
        SpeakerConfig config,
        boolean afterSave) implements CustomPacketPayload {

    public static final Type<SyncSpeakerConfigS2CPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "sync_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSpeakerConfigS2CPayload> STREAM_CODEC =
            StreamCodec.of(SyncSpeakerConfigS2CPayload::encode, SyncSpeakerConfigS2CPayload::decode);

    public SyncSpeakerConfigS2CPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SyncSpeakerConfigS2CPayload payload) {
        buf.writeBlockPos(payload.pos());
        SpeakerConfig.STREAM_CODEC.encode(buf, payload.config());
        buf.writeBoolean(payload.afterSave());
    }

    private static SyncSpeakerConfigS2CPayload decode(RegistryFriendlyByteBuf buf) {
        return new SyncSpeakerConfigS2CPayload(
                buf.readBlockPos(),
                SpeakerConfig.STREAM_CODEC.decode(buf),
                buf.readBoolean());
    }
}
