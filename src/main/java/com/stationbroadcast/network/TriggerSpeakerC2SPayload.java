package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record TriggerSpeakerC2SPayload(BlockPos pos) {
    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "trigger");

    public TriggerSpeakerC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
    }

    public static void write(FriendlyByteBuf buf, TriggerSpeakerC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
    }

    public static TriggerSpeakerC2SPayload read(FriendlyByteBuf buf) {
        return new TriggerSpeakerC2SPayload(buf.readBlockPos());
    }
}
