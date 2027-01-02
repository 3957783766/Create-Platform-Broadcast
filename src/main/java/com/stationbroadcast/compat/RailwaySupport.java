package com.stationbroadcast.compat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.Level;

/**
 * Unified availability and station-name lookup across the optional railway
 * integrations (Create Railways Navigator and Create: Simurail / Create).
 */
public final class RailwaySupport {
    private RailwaySupport() {
    }

    public static boolean isActive() {
        return (RailwayNavigatorCompat.isAvailable() && RailwayNavigatorCompat.isActive())
                || SimurailCompat.isAvailable();
    }

    public static List<String> knownStations(Level level) {
        Set<String> merged = new LinkedHashSet<>();
        if (RailwayNavigatorCompat.isAvailable() && RailwayNavigatorCompat.isActive()) {
            merged.addAll(RailwayNavigatorCompat.knownStations());
        }
        if (SimurailCompat.isAvailable()) {
            merged.addAll(SimurailCompat.knownStations(level));
        }
        List<String> sorted = new ArrayList<>(merged);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        if (sorted.size() > RailwayNavigatorCompat.MAX_SYNCED_STATIONS) {
            sorted = new ArrayList<>(sorted.subList(0, RailwayNavigatorCompat.MAX_SYNCED_STATIONS));
        }
        return List.copyOf(sorted);
    }
}
