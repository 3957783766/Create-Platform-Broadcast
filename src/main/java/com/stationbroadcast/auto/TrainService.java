package com.stationbroadcast.auto;

/**
 * A single upcoming train stop at the bound station, normalized from the
 * optional Create Railways Navigator API so announcement logic stays testable
 * without loading that mod.
 */
public record TrainService(
        String key,
        String trainName,
        String lineName,
        String platform,
        String destination,
        String stationName,
        long arrivalTicks,
        long departureTicks,
        long scheduledDepartureTicks,
        boolean cancelled,
        boolean terminus,
        boolean originating,
        boolean current,
        boolean passed) {

    public TrainService {
        key = key == null ? "" : key;
        trainName = trainName == null ? "" : trainName;
        lineName = lineName == null ? "" : lineName;
        platform = platform == null ? "" : platform;
        destination = destination == null ? "" : destination;
        stationName = stationName == null ? "" : stationName;
    }
}
