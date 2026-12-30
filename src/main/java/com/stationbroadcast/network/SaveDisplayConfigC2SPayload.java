package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.display.PlatformDisplayConfig;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SaveDisplayConfigC2SPayload(
        BlockPos pos,
        PlatformDisplayConfig config) implements CustomPacketPayload {

    public static final Type<SaveDisplayConfigC2SPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "save_display_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveDisplayConfigC2SPayload> STREAM_CODEC =
            StreamCodec.of(SaveDisplayConfigC2SPayload::encode, SaveDisplayConfigC2SPayload::decode);

    public SaveDisplayConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos").immutable();
        config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SaveDisplayConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        PlatformDisplayConfig.STREAM_CODEC.encode(buf, payload.config());
    }

    private static SaveDisplayConfigC2SPayload decode(RegistryFriendlyByteBuf buf) {
        return new SaveDisplayConfigC2SPayload(buf.readBlockPos(), PlatformDisplayConfig.STREAM_CODEC.decode(buf));
    }
}
