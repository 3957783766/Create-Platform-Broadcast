package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.display.PlatformDisplayConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SaveDisplayConfigC2SPayload(
        BlockPos pos,
        PlatformDisplayConfig config) {

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "save_display_config");

    public SaveDisplayConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos").immutable();
        config = Objects.requireNonNull(config, "config");
    }

    public static void write(FriendlyByteBuf buf, SaveDisplayConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        PlatformDisplayConfig.encode(buf, payload.config());
    }

    public static SaveDisplayConfigC2SPayload read(FriendlyByteBuf buf) {
        return new SaveDisplayConfigC2SPayload(buf.readBlockPos(), PlatformDisplayConfig.decode(buf));
    }
}
