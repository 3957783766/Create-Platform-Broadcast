package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.display.PlatformDisplayConfig;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

/**
 * Client-side cache of the latest platform display configuration received
 * from the server.
 */
public final class ClientDisplayConfigStore {
    public record Snapshot(
            PlatformDisplayConfig config,
            boolean afterSave,
            List<String> stations,
            boolean railwayAvailable,
            List<BlockPos> nearbyServers,
            int sourceState,
            String resolvedStation,
            String resolvedLineFilter,
            String resolvedTrainFilter,
            String resolvedPlatformFilter) {
        public Snapshot {
            config = config == null ? PlatformDisplayConfig.DEFAULT : config;
            stations = stations == null ? List.of() : List.copyOf(stations);
            nearbyServers = nearbyServers == null ? List.of() : List.copyOf(nearbyServers);
            resolvedStation = resolvedStation == null ? "" : resolvedStation;
            resolvedLineFilter = resolvedLineFilter == null ? "" : resolvedLineFilter;
            resolvedTrainFilter = resolvedTrainFilter == null ? "" : resolvedTrainFilter;
            resolvedPlatformFilter = resolvedPlatformFilter == null ? "" : resolvedPlatformFilter;
        }
    }

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static final Map<BlockPos, Snapshot> CONFIGS = new ConcurrentHashMap<>();
    private static final List<BiConsumer<BlockPos, Snapshot>> LISTENERS = new CopyOnWriteArrayList<>();

    private ClientDisplayConfigStore() {
    }

    public static void put(BlockPos pos, PlatformDisplayConfig config, boolean afterSave,
                           List<String> stations, boolean railwayAvailable, List<BlockPos> nearbyServers,
                           int sourceState, String resolvedStation, String resolvedLineFilter,
                           String resolvedTrainFilter, String resolvedPlatformFilter) {
        if (pos == null || config == null) {
            return;
        }
        BlockPos key = pos.immutable();
        Snapshot snapshot = new Snapshot(config, afterSave, stations, railwayAvailable, nearbyServers,
                sourceState, resolvedStation, resolvedLineFilter, resolvedTrainFilter, resolvedPlatformFilter);
        CONFIGS.put(key, snapshot);
        for (BiConsumer<BlockPos, Snapshot> listener : LISTENERS) {
            try {
                listener.accept(key, snapshot);
            } catch (RuntimeException e) {
                LOGGER.warn("Display config listener failed: {}", e.toString());
            }
        }
    }

    public static Snapshot get(BlockPos pos) {
        return pos == null ? null : CONFIGS.get(pos);
    }

    public static void addListener(BiConsumer<BlockPos, Snapshot> listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static void removeListener(BiConsumer<BlockPos, Snapshot> listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    public static void clear() {
        CONFIGS.clear();
    }
}
