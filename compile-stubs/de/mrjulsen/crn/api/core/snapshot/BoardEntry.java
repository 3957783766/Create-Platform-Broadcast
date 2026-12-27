package de.mrjulsen.crn.api.core.snapshot;

import de.mrjulsen.crn.api.core.StopVisitState;
import de.mrjulsen.crn.api.core.ref.LineRef;
import de.mrjulsen.crn.api.core.ref.StationRef;
import de.mrjulsen.crn.core.timing.StopTimes;
import java.util.UUID;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class BoardEntry {
    private BoardEntry() {
    }

    public UUID trainId() {
        return null;
    }

    public UUID sessionId() {
        return null;
    }

    public String trainName() {
        return null;
    }

    public int entryIndex() {
        return 0;
    }

    public String title() {
        return null;
    }

    public LineRef line() {
        return null;
    }

    public StationRef station() {
        return null;
    }

    public StationRef destination() {
        return null;
    }

    public String destinationText() {
        return null;
    }

    public StopTimes scheduled() {
        return null;
    }

    public StopTimes realtime() {
        return null;
    }

    public StopVisitState visitState() {
        return null;
    }

    public boolean isCancelled() {
        return false;
    }

    public boolean terminus() {
        return false;
    }

    public boolean originating() {
        return false;
    }
}
