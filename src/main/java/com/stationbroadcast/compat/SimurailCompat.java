package com.stationbroadcast.compat;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.auto.SimurailTrainPresence;
import com.stationbroadcast.config.AutoSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/**
 * Optional bridge to Create: Simurail. Simurail trains are Sable physics
 * sub-levels driven by physics bogeys that have no timetable; this bridge
 * enumerates loaded bogey groups and decides whether each train is currently
 * at a named Create station, using both bogey axle probes and the bogey's
 * projected world position as a fallback. Simurail and Create types are only
 * touched from the nested Impl class, which is not loaded unless both mods
 * are present.
 */
public final class SimurailCompat {
    public static final String SIMURAIL_MOD_ID = "simurail";
    public static final String CREATE_MOD_ID = "create";
    /** World-space distance from a station block within which a bogey counts as present. */
    public static final double STATION_PROXIMITY_RADIUS = 32.0;
    public static final int MAX_TRAIN_NAME_LENGTH = 64;

    private static final boolean AVAILABLE = ModList.get().isLoaded(SIMURAIL_MOD_ID)
            && ModList.get().isLoaded(CREATE_MOD_ID);
    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static boolean failureLogged;

    private SimurailCompat() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    /**
     * Names of Create stations known to the server railway manager, optionally
     * limited to the dimension of the given level.
     */
    public static List<String> knownStations(Level level) {
        if (!AVAILABLE) {
            return List.of();
        }
        try {
            return Impl.knownStations(level instanceof ServerLevel serverLevel ? serverLevel : null);
        } catch (Throwable t) {
            logFailure(t);
            return List.of();
        }
    }

    /**
     * Current Simurail trains in the given level and whether each is at the
     * named Create station.
     */
    public static List<SimurailTrainPresence> observeTrains(ServerLevel level, String stationName) {
        if (!AVAILABLE || level == null || stationName == null || stationName.isBlank()) {
            return List.of();
        }
        try {
            return Impl.observeTrains(level, stationName);
        } catch (Throwable t) {
            logFailure(t);
            return List.of();
        }
    }

    private static void logFailure(Throwable t) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.warn("Create: Simurail integration unavailable: {}", t.toString());
        }
    }

    private static final class Impl {
        private Impl() {
        }

        private static List<String> knownStations(ServerLevel level) {
            com.simibubi.create.content.trains.GlobalRailwayManager manager = manager(level);
            if (manager == null || manager.trackNetworks == null) {
                return List.of();
            }
            java.util.Set<String> names = new java.util.LinkedHashSet<>();
            for (com.simibubi.create.content.trains.graph.TrackGraph graph
                    : new ArrayList<>(manager.trackNetworks.values())) {
                for (com.simibubi.create.content.trains.station.GlobalStation station : stations(graph)) {
                    if (station.name == null) {
                        continue;
                    }
                    if (level != null && station.blockEntityDimension != null
                            && !level.dimension().equals(station.blockEntityDimension)) {
                        continue;
                    }
                    String clean = AutoSettings.sanitizeLine(station.name, AutoSettings.MAX_STATION_LENGTH);
                    if (!clean.isEmpty()) {
                        names.add(clean);
                    }
                }
            }
            List<String> sorted = new ArrayList<>(names);
            sorted.sort(String.CASE_INSENSITIVE_ORDER);
            if (sorted.size() > RailwayNavigatorCompat.MAX_SYNCED_STATIONS) {
                return List.copyOf(sorted.subList(0, RailwayNavigatorCompat.MAX_SYNCED_STATIONS));
            }
            return List.copyOf(sorted);
        }

        private static List<SimurailTrainPresence> observeTrains(ServerLevel level, String stationName) {
            String target = AutoSettings.sanitizeLine(stationName, AutoSettings.MAX_STATION_LENGTH);
            if (target.isEmpty()) {
                return List.of();
            }
            List<BlockPos> anchors = stationAnchors(level, target);
            List<com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity> loaded;
            try {
                loaded = new ArrayList<>(
                        com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity.LOADED_BOGEYS);
            } catch (RuntimeException e) {
                return List.of();
            }
            java.util.Set<com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup> seen =
                    java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            List<SimurailTrainPresence> result = new ArrayList<>();
            for (com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity bogey : loaded) {
                if (bogey == null || bogey.isRemoved() || bogey.getLevel() != level) {
                    continue;
                }
                com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup group;
                try {
                    group = bogey.getGroup();
                } catch (RuntimeException e) {
                    continue;
                }
                if (group == null || !seen.add(group)) {
                    continue;
                }
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity first = firstBogey(group, bogey);
                String key = trainKey(level, first);
                String name = trainName(group, first);
                boolean atStation = probeMatchesStation(group, first, target);
                if (!atStation && !anchors.isEmpty()) {
                    atStation = nearStation(level, group, first, anchors);
                }
                result.add(new SimurailTrainPresence(key, name, atStation));
            }
            return result;
        }

        private static com.simibubi.create.content.trains.GlobalRailwayManager manager(ServerLevel level) {
            if (level == null) {
                return com.simibubi.create.Create.RAILWAYS;
            }
            return com.simibubi.create.Create.RAILWAYS.sided(level);
        }

        private static java.util.Collection<com.simibubi.create.content.trains.station.GlobalStation> stations(
                com.simibubi.create.content.trains.graph.TrackGraph graph) {
            if (graph == null) {
                return List.of();
            }
            try {
                java.util.Collection<com.simibubi.create.content.trains.station.GlobalStation> stations =
                        graph.getPoints(com.simibubi.create.content.trains.graph.EdgePointType.STATION);
                return stations == null ? List.of() : stations;
            } catch (RuntimeException e) {
                return List.of();
            }
        }

        private static List<BlockPos> stationAnchors(ServerLevel level, String target) {
            com.simibubi.create.content.trains.GlobalRailwayManager manager = manager(level);
            List<BlockPos> anchors = new ArrayList<>();
            if (manager == null || manager.trackNetworks == null) {
                return anchors;
            }
            for (com.simibubi.create.content.trains.graph.TrackGraph graph
                    : new ArrayList<>(manager.trackNetworks.values())) {
                for (com.simibubi.create.content.trains.station.GlobalStation station : stations(graph)) {
                    if (!stationMatches(station.name, target)) {
                        continue;
                    }
                    if (station.blockEntityDimension != null
                            && !level.dimension().equals(station.blockEntityDimension)) {
                        continue;
                    }
                    if (station.blockEntityPos != null) {
                        anchors.add(station.blockEntityPos);
                    }
                }
            }
            return anchors;
        }

        private static boolean stationMatches(String rawName, String target) {
            if (rawName == null || target.isEmpty()) {
                return false;
            }
            return AutoSettings.sanitizeLine(rawName, AutoSettings.MAX_STATION_LENGTH).equals(target);
        }

        private static com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity firstBogey(
                com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup group,
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity fallback) {
            try {
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity first = group.getFirst();
                return first == null ? fallback : first;
            } catch (RuntimeException e) {
                return fallback;
            }
        }

        private static String trainKey(ServerLevel level,
                                       com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity first) {
            UUID subLevelId = SableCompat.subLevelId(first);
            String local = Long.toHexString(first.getBlockPos().asLong());
            if (subLevelId != null) {
                return subLevelId + ":" + local;
            }
            return level.dimension().location() + ":" + local;
        }

        private static String trainName(com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup group,
                                        com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity first) {
            String raw = null;
            try {
                Component display = group.displayName;
                if (display != null) {
                    raw = display.getString();
                }
            } catch (RuntimeException e) {
                raw = null;
            }
            if (raw == null || raw.isBlank()) {
                try {
                    Component name = first.getDisplayName();
                    if (name != null) {
                        raw = name.getString();
                    }
                } catch (RuntimeException e) {
                    raw = null;
                }
            }
            String clean = AutoSettings.sanitizeLine(raw, MAX_TRAIN_NAME_LENGTH);
            return clean.isEmpty() ? "列车" : clean;
        }

        private static boolean probeMatchesStation(
                com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup group,
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity fallback,
                String target) {
            List<com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity> bogeys = null;
            try {
                bogeys = group.bogeys;
            } catch (RuntimeException e) {
                bogeys = null;
            }
            if (bogeys == null || bogeys.isEmpty()) {
                return bogeyProbesStation(fallback, target);
            }
            for (com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity bogey : new ArrayList<>(bogeys)) {
                if (bogey != null && bogeyProbesStation(bogey, target)) {
                    return true;
                }
            }
            return false;
        }

        private static boolean bogeyProbesStation(
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity bogey, String target) {
            return axleProbesStation(safeAxle(bogey, true), target)
                    || axleProbesStation(safeAxle(bogey, false), target);
        }

        private static com.crystaelix.simurail.content.bogey.PhysicsBogeyAxle safeAxle(
                com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity bogey, boolean front) {
            try {
                return bogey.getAxle(front);
            } catch (RuntimeException e) {
                return null;
            }
        }

        private static boolean axleProbesStation(
                com.crystaelix.simurail.content.bogey.PhysicsBogeyAxle axle, String target) {
            if (axle == null) {
                return false;
            }
            List<com.crystaelix.simurail.content.bogey.PhysicsBogeyProbeData.PointData<?>> points;
            try {
                com.crystaelix.simurail.content.bogey.PhysicsBogeyProbeData data = axle.getProbeData();
                if (data == null) {
                    return false;
                }
                points = data.getPoints();
            } catch (RuntimeException e) {
                return false;
            }
            if (points == null || points.isEmpty()) {
                return false;
            }
            for (com.crystaelix.simurail.content.bogey.PhysicsBogeyProbeData.PointData<?> point : points) {
                if (point instanceof com.crystaelix.simurail.content.bogey.PhysicsBogeyProbeData.StationData station
                        && stationMatches(station.name, target)) {
                    return true;
                }
            }
            return false;
        }

        private static boolean nearStation(ServerLevel level,
                                           com.crystaelix.simurail.content.bogey.PhysicsBogeyGroup group,
                                           com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity fallback,
                                           List<BlockPos> anchors) {
            List<com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity> candidates = new ArrayList<>();
            try {
                List<com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity> bogeys = group.bogeys;
                if (bogeys != null) {
                    candidates.addAll(bogeys);
                }
            } catch (RuntimeException e) {
                candidates.clear();
            }
            if (candidates.isEmpty()) {
                candidates.add(fallback);
            }
            double radiusSq = STATION_PROXIMITY_RADIUS * STATION_PROXIMITY_RADIUS;
            for (com.crystaelix.simurail.content.bogey.PhysicsBogeyBlockEntity bogey : candidates) {
                if (bogey == null || bogey.isRemoved()) {
                    continue;
                }
                Vec3 world = SableCompat.projectToWorld(level, Vec3.atCenterOf(bogey.getBlockPos()));
                if (world == null) {
                    continue;
                }
                for (BlockPos anchor : anchors) {
                    if (world.distanceToSqr(Vec3.atCenterOf(anchor)) <= radiusSq) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
