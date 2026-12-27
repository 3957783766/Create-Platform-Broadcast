package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record TriggerSpeakerC2SPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<TriggerSpeakerC2SPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "trigger"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TriggerSpeakerC2SPayload> STREAM_CODEC =
            StreamCodec.of(TriggerSpeakerC2SPayload::encode, TriggerSpeakerC2SPayload::decode);

    public TriggerSpeakerC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, TriggerSpeakerC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
    }

    private static TriggerSpeakerC2SPayload decode(RegistryFriendlyByteBuf buf) {
        return new TriggerSpeakerC2SPayload(buf.readBlockPos());
    }
}
