package de.mrjulsen.crn.api.core.ref;

import java.util.UUID;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class LineRef {
    public static final LineRef NONE = null;

    private LineRef() {
    }

    public UUID id() {
        return null;
    }

    public String name() {
        return "";
    }

    public boolean hasName() {
        return false;
    }

    public boolean isKnown() {
        return false;
    }

    public String nameOr(String fallback) {
        return fallback;
    }
}
