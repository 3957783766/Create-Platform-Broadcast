package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record SaveSpeakerConfigC2SPayload(
        BlockPos pos,
        SpeakerConfig config) {

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "save_config");

    public SaveSpeakerConfigC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
    }

    public static void write(FriendlyByteBuf buf, SaveSpeakerConfigC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        SpeakerConfig.encode(buf, payload.config());
    }

    public static SaveSpeakerConfigC2SPayload read(FriendlyByteBuf buf) {
        return new SaveSpeakerConfigC2SPayload(buf.readBlockPos(), SpeakerConfig.decode(buf));
    }
}
