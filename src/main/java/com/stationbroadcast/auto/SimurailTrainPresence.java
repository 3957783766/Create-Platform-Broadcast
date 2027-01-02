package com.stationbroadcast.auto;

/**
 * Snapshot of one Simurail physics bogey group (a coupled train) as seen by
 * the optional compatibility layer. {@code atStation} is true while any bogey
 * of the group probes or physically sits at the bound Create station.
 */
public record SimurailTrainPresence(String key, String name, boolean atStation) {
    public SimurailTrainPresence {
        key = key == null ? "" : key;
        name = name == null ? "" : name;
    }
}
