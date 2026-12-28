package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import io.netty.handler.codec.DecoderException;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ServerActionC2SPayload(BlockPos pos, Action action) implements CustomPacketPayload {

    public enum Action {
        TOGGLE_BIND,
        SCAN_BIND,
        REMOTE_BROADCAST,
        TRIGGER_BOUND;

        private static final Action[] VALUES = values();

        public static Action byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : null;
        }
    }

    public static final Type<ServerActionC2SPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "server_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerActionC2SPayload> STREAM_CODEC =
            StreamCodec.of(ServerActionC2SPayload::encode, ServerActionC2SPayload::decode);

    public ServerActionC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        action = Objects.requireNonNull(action, "action");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, ServerActionC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        buf.writeVarInt(payload.action().ordinal());
    }

    private static ServerActionC2SPayload decode(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int id = buf.readVarInt();
        Action action = Action.byId(id);
        if (action == null) {
            throw new DecoderException("Invalid server action: " + id);
        }
        return new ServerActionC2SPayload(pos, action);
    }
}
