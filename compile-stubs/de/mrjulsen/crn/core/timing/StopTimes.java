package de.mrjulsen.crn.core.timing;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class StopTimes {
    public static final StopTimes UNKNOWN = null;

    private StopTimes() {
    }

    public boolean isKnown() {
        return false;
    }

    public long arrival() {
        return -1L;
    }

    public long departure() {
        return -1L;
    }

    public long minDeparture() {
        return -1L;
    }
}
