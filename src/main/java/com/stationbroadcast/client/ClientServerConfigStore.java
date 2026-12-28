package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

/**
 * Client-side cache of the latest broadcast server configuration received from
 * the server.
 */
public final class ClientServerConfigStore {
    public record Snapshot(BroadcastServerConfig config, boolean afterSave, boolean bindingMode) {
    }

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static final Map<BlockPos, Snapshot> CONFIGS = new ConcurrentHashMap<>();
    private static final List<BiConsumer<BlockPos, Snapshot>> LISTENERS = new CopyOnWriteArrayList<>();

    private ClientServerConfigStore() {
    }

    public static void put(BlockPos pos, BroadcastServerConfig config, boolean afterSave, boolean bindingMode) {
        if (pos == null || config == null) {
            return;
        }
        Snapshot snapshot = new Snapshot(config, afterSave, bindingMode);
        CONFIGS.put(pos, snapshot);
        for (BiConsumer<BlockPos, Snapshot> listener : LISTENERS) {
            try {
                listener.accept(pos, snapshot);
            } catch (RuntimeException e) {
                LOGGER.warn("Server config listener failed: {}", e.toString());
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
