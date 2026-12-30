package com.stationbroadcast.network;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.AutoSettings;
import com.stationbroadcast.display.PlatformDisplayConfig;
import com.stationbroadcast.server.PlatformDisplayManager;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncDisplayConfigS2CPayload(
        BlockPos pos,
        PlatformDisplayConfig config,
        boolean afterSave,
        List<String> stations,
        boolean railwayAvailable,
        List<BlockPos> nearbyServers,
        int sourceState,
        String resolvedStation,
        String resolvedLineFilter,
        String resolvedTrainFilter,
        String resolvedPlatformFilter) implements CustomPacketPayload {

    public static final int MAX_STATIONS = 256;
    public static final int MAX_NEARBY_SERVERS = PlatformDisplayManager.MAX_NEARBY_SERVERS;
    public static final int MAX_RESOLVED_SUMMARY_LENGTH = 256;

    public static final Type<SyncDisplayConfigS2CPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "sync_display_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncDisplayConfigS2CPayload> STREAM_CODEC =
            StreamCodec.of(SyncDisplayConfigS2CPayload::encode, SyncDisplayConfigS2CPayload::decode);

    public SyncDisplayConfigS2CPayload {
        pos = Objects.requireNonNull(pos, "pos").immutable();
        config = Objects.requireNonNull(config, "config");
        stations = normalizeStations(stations);
        nearbyServers = normalizeServers(nearbyServers);
        sourceState = Math.max(PlatformDisplayManager.STATE_OWN,
                Math.min(PlatformDisplayManager.STATE_SERVER_MISSING, sourceState));
        resolvedStation = AutoSettings.sanitizeLine(resolvedStation, AutoSettings.MAX_STATION_LENGTH);
        resolvedLineFilter = AutoSettings.sanitizeLine(resolvedLineFilter, AutoSettings.MAX_FILTER_LENGTH);
        resolvedTrainFilter = AutoSettings.sanitizeLine(resolvedTrainFilter, AutoSettings.MAX_FILTER_LENGTH);
        resolvedPlatformFilter = AutoSettings.sanitizeLine(resolvedPlatformFilter, AutoSettings.MAX_FILTER_LENGTH);
    }

    private static List<String> normalizeStations(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String station : raw) {
            String clean = AutoSettings.sanitizeLine(station, AutoSettings.MAX_STATION_LENGTH);
            if (!clean.isEmpty()) {
                unique.add(clean);
                if (unique.size() >= MAX_STATIONS) {
                    break;
                }
            }
        }
        return List.copyOf(unique);
    }

    private static List<BlockPos> normalizeServers(List<BlockPos> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<BlockPos> unique = new LinkedHashSet<>();
        for (BlockPos pos : raw) {
            if (pos != null) {
                unique.add(pos.immutable());
                if (unique.size() >= MAX_NEARBY_SERVERS) {
                    break;
                }
            }
        }
        return List.copyOf(unique);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SyncDisplayConfigS2CPayload payload) {
        buf.writeBlockPos(payload.pos());
        PlatformDisplayConfig.STREAM_CODEC.encode(buf, payload.config());
        buf.writeBoolean(payload.afterSave());
        buf.writeVarInt(payload.stations().size());
        for (String station : payload.stations()) {
            buf.writeUtf(station, AutoSettings.MAX_STATION_LENGTH);
        }
        buf.writeBoolean(payload.railwayAvailable());
        buf.writeVarInt(payload.nearbyServers().size());
        for (BlockPos serverPos : payload.nearbyServers()) {
            buf.writeBlockPos(serverPos);
        }
        buf.writeVarInt(payload.sourceState());
        buf.writeUtf(payload.resolvedStation(), AutoSettings.MAX_STATION_LENGTH);
        buf.writeUtf(payload.resolvedLineFilter(), AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(payload.resolvedTrainFilter(), AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(payload.resolvedPlatformFilter(), AutoSettings.MAX_FILTER_LENGTH);
    }

    private static SyncDisplayConfigS2CPayload decode(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        PlatformDisplayConfig config = PlatformDisplayConfig.STREAM_CODEC.decode(buf);
        boolean afterSave = buf.readBoolean();
        int stationCount = buf.readVarInt();
        if (stationCount < 0 || stationCount > MAX_STATIONS) {
            throw new DecoderException("Invalid display station count: " + stationCount);
        }
        List<String> stations = new ArrayList<>(stationCount);
        for (int i = 0; i < stationCount; i++) {
            stations.add(buf.readUtf(AutoSettings.MAX_STATION_LENGTH));
        }
        boolean railwayAvailable = buf.readBoolean();
        int serverCount = buf.readVarInt();
        if (serverCount < 0 || serverCount > MAX_NEARBY_SERVERS) {
            throw new DecoderException("Invalid display server count: " + serverCount);
        }
        List<BlockPos> nearbyServers = new ArrayList<>(serverCount);
        for (int i = 0; i < serverCount; i++) {
            nearbyServers.add(buf.readBlockPos());
        }
        int sourceState = buf.readVarInt();
        if (sourceState < PlatformDisplayManager.STATE_OWN
                || sourceState > PlatformDisplayManager.STATE_SERVER_MISSING) {
            throw new DecoderException("Invalid display source state: " + sourceState);
        }
        String resolvedStation = buf.readUtf(AutoSettings.MAX_STATION_LENGTH);
        String resolvedLineFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        String resolvedTrainFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        String resolvedPlatformFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        return new SyncDisplayConfigS2CPayload(pos, config, afterSave, stations, railwayAvailable,
                nearbyServers, sourceState, resolvedStation, resolvedLineFilter,
                resolvedTrainFilter, resolvedPlatformFilter);
    }
}
