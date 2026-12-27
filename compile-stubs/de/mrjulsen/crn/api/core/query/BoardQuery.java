package de.mrjulsen.crn.api.core.query;

/** Compile-time stub only (never packaged). Binary signatures match CRN 0.10.x. */
public final class BoardQuery {
    private BoardQuery() {
    }

    public static BoardQuery defaults() {
        return null;
    }

    public BoardQuery from(long time) {
        return this;
    }

    public BoardQuery within(long ticks) {
        return this;
    }

    public BoardQuery withLimit(int limit) {
        return this;
    }

    public BoardQuery withCancelled(boolean include) {
        return this;
    }

    public BoardQuery withUnreliable(boolean include) {
        return this;
    }
}
