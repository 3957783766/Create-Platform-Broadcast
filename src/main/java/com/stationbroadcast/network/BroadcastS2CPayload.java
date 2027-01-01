package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record BroadcastS2CPayload(
        String text,
        int volume,
        double speed,
        boolean playStart,
        boolean playEnd) {

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "broadcast");

    public BroadcastS2CPayload {
        text = SpeakerConfig.sanitizeText(text);
        volume = SpeakerConfig.clampVolume(volume);
        speed = SpeakerConfig.clampSpeed(speed);
    }

    public static void write(FriendlyByteBuf buf, BroadcastS2CPayload payload) {
        buf.writeUtf(payload.text(), SpeakerConfig.MAX_TEXT_LENGTH);
        buf.writeVarInt(payload.volume());
        buf.writeDouble(payload.speed());
        buf.writeBoolean(payload.playStart());
        buf.writeBoolean(payload.playEnd());
    }

    public static BroadcastS2CPayload read(FriendlyByteBuf buf) {
        return new BroadcastS2CPayload(
                buf.readUtf(SpeakerConfig.MAX_TEXT_LENGTH),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readBoolean(),
                buf.readBoolean());
    }
}
