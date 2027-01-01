package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import io.netty.handler.codec.DecoderException;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ServerActionC2SPayload(BlockPos pos, Action action) {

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

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "server_action");

    public ServerActionC2SPayload {
        pos = Objects.requireNonNull(pos, "pos");
        action = Objects.requireNonNull(action, "action");
    }

    public static void write(FriendlyByteBuf buf, ServerActionC2SPayload payload) {
        buf.writeBlockPos(payload.pos());
        buf.writeVarInt(payload.action().ordinal());
    }

    public static ServerActionC2SPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int id = buf.readVarInt();
        Action action = Action.byId(id);
        if (action == null) {
            throw new DecoderException("Invalid server action: " + id);
        }
        return new ServerActionC2SPayload(pos, action);
    }
}
