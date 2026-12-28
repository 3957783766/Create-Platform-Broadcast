package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncServerConfigS2CPayload(
        BlockPos pos,
        BroadcastServerConfig config,
        boolean afterSave,
        boolean bindingMode) implements CustomPacketPayload {

    public static final Type<SyncServerConfigS2CPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "sync_server_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncServerConfigS2CPayload> STREAM_CODEC =
            StreamCodec.of(SyncServerConfigS2CPayload::encode, SyncServerConfigS2CPayload::decode);

    public SyncServerConfigS2CPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SyncServerConfigS2CPayload payload) {
        buf.writeBlockPos(payload.pos());
        BroadcastServerConfig.STREAM_CODEC.encode(buf, payload.config());
        buf.writeBoolean(payload.afterSave());
        buf.writeBoolean(payload.bindingMode());
    }

    private static SyncServerConfigS2CPayload decode(RegistryFriendlyByteBuf buf) {
        return new SyncServerConfigS2CPayload(
                buf.readBlockPos(),
                BroadcastServerConfig.STREAM_CODEC.decode(buf),
                buf.readBoolean(),
                buf.readBoolean());
    }
}
