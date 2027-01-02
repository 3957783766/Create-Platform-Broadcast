package com.simibubi.create.content.trains.graph;

import com.simibubi.create.content.trains.signal.TrackEdgePoint;
import java.util.Collection;

/**
 * Compile-time stub for the subset of Create's TrackGraph used by the
 * optional Simurail integration. Never packaged.
 */
public class TrackGraph {
    public <T extends TrackEdgePoint> Collection<T> getPoints(EdgePointType<T> type) {
        throw new UnsupportedOperationException("compile-time stub");
    }
}
