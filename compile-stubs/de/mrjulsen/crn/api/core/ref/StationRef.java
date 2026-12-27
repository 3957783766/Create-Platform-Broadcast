package de.mrjulsen.crn.api.core.ref;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class StationRef {
    public static final StationRef NONE = null;

    private StationRef() {
    }

    public String name() {
        return "";
    }

    public String displayName() {
        return "";
    }

    public String platform() {
        return "";
    }

    public boolean hasPlatform() {
        return false;
    }

    public boolean isKnown() {
        return false;
    }

    public boolean matches(String value) {
        return false;
    }
}
