package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.AutoSettings;
import com.stationbroadcast.config.SpeakerConfig;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SyncSpeakerConfigS2CPayload(
        BlockPos pos,
        SpeakerConfig config,
        boolean afterSave,
        List<String> stations,
        boolean railwayAvailable) {

    public static final int MAX_STATIONS = 512;

    public static final ResourceLocation ID = new ResourceLocation(StationBroadcastMod.MOD_ID, "sync_config");

    public SyncSpeakerConfigS2CPayload {
        pos = Objects.requireNonNull(pos, "pos");
        config = Objects.requireNonNull(config, "config");
        stations = stations == null ? List.of() : List.copyOf(stations);
    }

    public static void write(FriendlyByteBuf buf, SyncSpeakerConfigS2CPayload payload) {
        buf.writeBlockPos(payload.pos());
        SpeakerConfig.encode(buf, payload.config());
        buf.writeBoolean(payload.afterSave());
        List<String> stations = payload.stations();
        int count = Math.min(stations.size(), MAX_STATIONS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            String name = stations.get(i);
            buf.writeUtf(name == null ? "" : name, AutoSettings.MAX_STATION_LENGTH);
        }
        buf.writeBoolean(payload.railwayAvailable());
    }

    public static SyncSpeakerConfigS2CPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        SpeakerConfig config = SpeakerConfig.decode(buf);
        boolean afterSave = buf.readBoolean();
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_STATIONS) {
            throw new DecoderException("Invalid station count: " + count);
        }
        List<String> stations = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            stations.add(buf.readUtf(AutoSettings.MAX_STATION_LENGTH));
        }
        boolean railwayAvailable = buf.readBoolean();
        return new SyncSpeakerConfigS2CPayload(pos, config, afterSave, stations, railwayAvailable);
    }
}
