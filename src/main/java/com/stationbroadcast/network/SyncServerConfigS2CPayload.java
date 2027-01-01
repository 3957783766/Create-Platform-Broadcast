package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SyncServerConfigS2CPayload(
        BlockPos pos,
        BroadcastServerConfig config,
        boolean afterSave,
        boolean bindingMode) {

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "sync_server_config");

    public SyncServerConfigS2CPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    public static void write(FriendlyByteBuf buf, SyncServerConfigS2CPayload payload) {
        buf.writeBlockPos(payload.pos());
        BroadcastServerConfig.encode(buf, payload.config());
        buf.writeBoolean(payload.afterSave());
        buf.writeBoolean(payload.bindingMode());
    }

    public static SyncServerConfigS2CPayload read(FriendlyByteBuf buf) {
        return new SyncServerConfigS2CPayload(
                buf.readBlockPos(),
                BroadcastServerConfig.decode(buf),
                buf.readBoolean(),
                buf.readBoolean());
    }
}
