package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.SpeakerConfig;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Client-side cache of the latest speaker configuration received from the server.
 */
public final class ClientSpeakerConfigStore {
    public record Snapshot(SpeakerConfig config, boolean afterSave, List<String> stations, boolean railwayAvailable) {
        public Snapshot {
            stations = stations == null ? List.of() : List.copyOf(stations);
        }
    }

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static final Map<BlockPos, Snapshot> CONFIGS = new ConcurrentHashMap<>();
    private static final List<BiConsumer<BlockPos, Snapshot>> LISTENERS = new CopyOnWriteArrayList<>();

    private ClientSpeakerConfigStore() {
    }

    public static void put(BlockPos pos, SpeakerConfig config, boolean afterSave,
                           List<String> stations, boolean railwayAvailable) {
        if (pos == null || config == null) {
            return;
        }
        Snapshot snapshot = new Snapshot(config, afterSave, stations, railwayAvailable);
        CONFIGS.put(pos, snapshot);
        for (BiConsumer<BlockPos, Snapshot> listener : LISTENERS) {
            try {
                listener.accept(pos, snapshot);
            } catch (RuntimeException e) {
                LOGGER.warn("Speaker config listener failed: {}", e.toString());
            }
        }
    }

    public static void put(BlockPos pos, SpeakerConfig config, boolean afterSave) {
        put(pos, config, afterSave, List.of(), false);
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
