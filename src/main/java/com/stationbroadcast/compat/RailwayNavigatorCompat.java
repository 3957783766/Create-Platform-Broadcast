package com.stationbroadcast.compat;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.auto.TrainService;
import com.stationbroadcast.config.AutoSettings;
import de.mrjulsen.crn.api.core.RailwayBackendApi;
import de.mrjulsen.crn.api.core.StopVisitState;
import de.mrjulsen.crn.api.core.query.BoardQuery;
import de.mrjulsen.crn.api.core.ref.LineRef;
import de.mrjulsen.crn.api.core.ref.StationRef;
import de.mrjulsen.crn.api.core.snapshot.BoardEntry;
import de.mrjulsen.crn.core.timing.StopTimes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * Optional bridge to Create Railways Navigator's {@code RailwayBackendApi}.
 * All CRN types are isolated in the nested Impl class, which is only loaded
 * when the mod is installed, so the base mod still runs without CRN.
 */
public final class RailwayNavigatorCompat {
    public static final String CRN_MOD_ID = "createrailwaysnavigator";
    public static final int MAX_SYNCED_STATIONS = 256;
    public static final int MAX_BOARD_ENTRIES = 64;

    private static final boolean AVAILABLE = FabricLoader.getInstance().isModLoaded(CRN_MOD_ID);
    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static boolean failureLogged;

    private RailwayNavigatorCompat() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    public static boolean isActive() {
        if (!AVAILABLE) {
            return false;
        }
        try {
            return Impl.isActive();
        } catch (Throwable t) {
            logFailure(t);
            return false;
        }
    }

    public static long currentTime(long fallbackTicks) {
        if (!AVAILABLE) {
            return fallbackTicks;
        }
        try {
            return Impl.currentTime(fallbackTicks);
        } catch (Throwable t) {
            logFailure(t);
            return fallbackTicks;
        }
    }

    public static List<String> knownStations() {
        if (!AVAILABLE) {
            return List.of();
        }
        try {
            return Impl.knownStations();
        } catch (Throwable t) {
            logFailure(t);
            return List.of();
        }
    }

    public static List<TrainService> getUpcomingServices(String stationName, long nowTicks, long horizonTicks) {
        if (!AVAILABLE || stationName == null || stationName.isBlank()) {
            return List.of();
        }
        try {
            return Impl.getUpcomingServices(stationName, nowTicks, horizonTicks);
        } catch (Throwable t) {
            logFailure(t);
            return List.of();
        }
    }

    private static void logFailure(Throwable t) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.warn("Create Railways Navigator integration unavailable: {}", t.toString());
        }
    }

    private static String sanitizeStationName(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.strip();
        if (trimmed.length() <= AutoSettings.MAX_STATION_LENGTH) {
            return trimmed;
        }
        StringBuilder out = new StringBuilder(AutoSettings.MAX_STATION_LENGTH);
        int i = 0;
        while (i < trimmed.length()) {
            int cp = trimmed.codePointAt(i);
            int need = Character.charCount(cp);
            if (out.length() + need > AutoSettings.MAX_STATION_LENGTH) {
                break;
            }
            out.appendCodePoint(cp);
            i += need;
        }
        return out.toString();
    }

    private static final class Impl {
        private Impl() {
        }

        private static boolean isActive() {
            return RailwayBackendApi.isActive();
        }

        private static long currentTime(long fallbackTicks) {
            return RailwayBackendApi.isActive() ? RailwayBackendApi.getCurrentTime() : fallbackTicks;
        }

        private static List<String> knownStations() {
            if (!RailwayBackendApi.isActive()) {
                return List.of();
            }
            Set<String> names = RailwayBackendApi.getKnownStations();
            if (names == null || names.isEmpty()) {
                return List.of();
            }
            List<String> sorted = new ArrayList<>();
            for (String name : names) {
                String clean = sanitizeStationName(name);
                if (!clean.isEmpty()) {
                    sorted.add(clean);
                }
            }
            sorted.sort(String.CASE_INSENSITIVE_ORDER);
            if (sorted.size() > MAX_SYNCED_STATIONS) {
                return List.copyOf(sorted.subList(0, MAX_SYNCED_STATIONS));
            }
            return List.copyOf(sorted);
        }

        private static List<TrainService> getUpcomingServices(String stationName, long nowTicks, long horizonTicks) {
            if (!RailwayBackendApi.isActive()) {
                return List.of();
            }
            long now = RailwayBackendApi.getCurrentTime();
            long horizon = Math.max(20L, horizonTicks);
            BoardQuery query = BoardQuery.defaults()
                    .from(now)
                    .within(horizon)
                    .withLimit(MAX_BOARD_ENTRIES)
                    .withCancelled(true);
            List<BoardEntry> entries = RailwayBackendApi.getBoard(stationName, query);
            if (entries == null || entries.isEmpty()) {
                return List.of();
            }
            List<TrainService> result = new ArrayList<>(entries.size());
            for (BoardEntry entry : entries) {
                if (entry == null) {
                    continue;
                }
                try {
                    TrainService service = toService(entry, stationName);
                    if (service != null) {
                        result.add(service);
                    }
                } catch (RuntimeException e) {
                    LOGGER.debug("Skipping malformed CRN board entry: {}", e.toString());
                }
            }
            return result;
        }

        private static TrainService toService(BoardEntry entry, String boundStation) {
            UUID trainId = entry.trainId();
            UUID sessionId = entry.sessionId();
            String base = sessionId != null ? sessionId.toString()
                    : trainId != null ? trainId.toString() : boundStation;
            String key = base + "#" + entry.entryIndex();

            StopTimes scheduled = entry.scheduled();
            StopTimes realtime = entry.realtime();
            long scheduledArrival = scheduled != null && scheduled.isKnown() ? scheduled.arrival() : -1L;
            long scheduledDeparture = scheduled != null && scheduled.isKnown() ? scheduled.departure() : -1L;
            long arrival = -1L;
            long departure = -1L;
            if (realtime != null && realtime.isKnown()) {
                arrival = realtime.arrival();
                departure = realtime.departure();
            }
            if (arrival < 0L) {
                arrival = scheduledArrival;
            }
            if (departure < 0L) {
                departure = scheduledDeparture;
            }

            String lineName = "";
            LineRef line = entry.line();
            if (line != null && line.hasName()) {
                String name = line.nameOr("");
                lineName = name == null ? "" : name;
            }

            StationRef stationRef = entry.station();
            String stationName = boundStation;
            String platform = "";
            if (stationRef != null) {
                if (stationRef.isKnown()) {
                    String display = stationRef.displayName();
                    if (display != null && !display.isBlank()) {
                        stationName = display;
                    }
                }
                if (stationRef.hasPlatform()) {
                    String p = stationRef.platform();
                    platform = p == null ? "" : p;
                }
            }

            String trainName = entry.trainName();
            String destination = entry.destinationText();
            StopVisitState visitState = entry.visitState();
            boolean current = visitState == StopVisitState.CURRENT;
            boolean passed = visitState == StopVisitState.PASSED;

            return new TrainService(
                    key,
                    trainName == null ? "" : trainName,
                    lineName,
                    platform,
                    destination == null ? "" : destination,
                    stationName,
                    arrival,
                    departure,
                    scheduledDeparture,
                    entry.isCancelled(),
                    entry.terminus(),
                    entry.originating(),
                    current,
                    passed);
        }
    }
}
