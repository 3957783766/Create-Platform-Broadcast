package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SaveServerConfigC2SPayload(
        BlockPos pos,
        BroadcastServerConfig config) implements CustomPacketPayload {

    public static final Type<SaveServerConfigC2SPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "save_server_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveServerConfigC2SPayload> STREAM_CODEC =
            StreamCodec.of(SaveServerConfigC2SPayload::encode, SaveServerConfigC2SPayload::decode);

    public SaveServerConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SaveServerConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        BroadcastServerConfig.STREAM_CODEC.encode(buf, payload.config());
    }

    private static SaveServerConfigC2SPayload decode(RegistryFriendlyByteBuf buf) {
        return new SaveServerConfigC2SPayload(buf.readBlockPos(), BroadcastServerConfig.STREAM_CODEC.decode(buf));
    }
}
