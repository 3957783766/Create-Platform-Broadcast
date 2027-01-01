package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SaveServerConfigC2SPayload(
        BlockPos pos,
        BroadcastServerConfig config) {

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "save_server_config");

    public SaveServerConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    public static void write(FriendlyByteBuf buf, SaveServerConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        BroadcastServerConfig.encode(buf, payload.config());
    }

    public static SaveServerConfigC2SPayload read(FriendlyByteBuf buf) {
        return new SaveServerConfigC2SPayload(buf.readBlockPos(), BroadcastServerConfig.decode(buf));
    }
}
