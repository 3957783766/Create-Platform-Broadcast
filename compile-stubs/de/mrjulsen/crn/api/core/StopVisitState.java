package de.mrjulsen.crn.api.core;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public enum StopVisitState {
    PASSED,
    CURRENT,
    UPCOMING;

    public boolean isPending() {
        return this == UPCOMING;
    }
}
