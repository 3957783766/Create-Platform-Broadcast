package de.mrjulsen.crn.api.core;

import de.mrjulsen.crn.api.core.query.BoardQuery;
import de.mrjulsen.crn.api.core.snapshot.BoardEntry;
import java.util.List;
import java.util.Set;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class RailwayBackendApi {
    private RailwayBackendApi() {
    }

    public static boolean isActive() {
        return false;
    }

    public static long getCurrentTime() {
        return 0L;
    }

    public static List<BoardEntry> getBoard(String stationName, BoardQuery query) {
        return null;
    }

    public static Set<String> getKnownStations() {
        return null;
    }
}
