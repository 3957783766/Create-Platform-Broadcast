package com.stationbroadcast.auto;

import com.stationbroadcast.config.AutoSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure event-driven decision logic for Create: Simurail trains. Simurail has
 * no timetable or schedule, so announcements are driven only by a train
 * entering the bound station (arrival + check-in start, optionally repeated)
 * and leaving it (check-in stop).
 */
public final class SimurailAutoEngine {

    public static final String STATE_KEY_PREFIX = "simurail:";

    private SimurailAutoEngine() {
    }

    public static String stateKeyPrefix(String trainKey) {
        return STATE_KEY_PREFIX + trainKey + "@";
    }

    public static List<AutoBroadcastEngine.Action> evaluate(AutoSettings auto, String boundStation,
                                                           List<SimurailTrainPresence> trains,
                                                           long nowTicks, AutoBroadcastState state) {
        List<AutoBroadcastEngine.Action> actions = new ArrayList<>();
        if (auto == null || state == null || !auto.enabled()) {
            return actions;
        }
        state.prune(nowTicks, AutoBroadcastEngine.STATE_TTL_TICKS);
        long repeatTicks = auto.repeatIntervalSeconds() * AutoBroadcastText.TICKS_PER_SECOND;
        Set<String> seenTrainKeys = new HashSet<>();
        List<String> keys = new ArrayList<>(state.snapshot().keySet());
        if (trains != null) {
            for (SimurailTrainPresence train : trains) {
                if (train == null || train.key().isEmpty() || !seenTrainKeys.add(train.key())) {
                    continue;
                }
                String prefix = stateKeyPrefix(train.key());
                String activeKey = null;
                for (String key : keys) {
                    if (!key.startsWith(prefix)) {
                        continue;
                    }
                    AutoBroadcastState.ServiceState existing = state.get(key);
                    if (existing != null && !existing.stopAnnounced) {
                        activeKey = key;
                        break;
                    }
                }
                TrainService service = toService(train, boundStation);
                boolean allowed = AutoBroadcastText.matchesFilters(auto, service);
                if (train.atStation()) {
                    AutoBroadcastState.ServiceState record;
                    if (activeKey == null) {
                        activeKey = prefix + nowTicks;
                        record = state.getOrCreate(activeKey, nowTicks);
                        keys.add(activeKey);
                    } else {
                        record = state.get(activeKey);
                    }
                    if (record == null) {
                        continue;
                    }
                    record.lastSeenTick = nowTicks;
                    if (!allowed) {
                        continue;
                    }
                    if (!record.startAnnounced) {
                        record.startAnnounced = true;
                        record.lastStartTick = nowTicks;
                        if (auto.announceArrival() && !record.arrivalAnnounced) {
                            record.arrivalAnnounced = true;
                            addAction(actions, auto, AutoBroadcastEngine.Kind.ARRIVAL,
                                    auto.arrivalTemplate(), service, boundStation);
                        }
                        addAction(actions, auto, AutoBroadcastEngine.Kind.START,
                                auto.startTemplate(), service, boundStation);
                    } else if (repeatTicks > 0 && (record.lastStartTick == Long.MIN_VALUE
                            || (nowTicks - record.lastStartTick) >= repeatTicks)) {
                        record.lastStartTick = nowTicks;
                        addAction(actions, auto, AutoBroadcastEngine.Kind.START,
                                auto.startTemplate(), service, boundStation);
                    }
                } else if (activeKey != null) {
                    AutoBroadcastState.ServiceState record = state.get(activeKey);
                    if (record != null && !record.stopAnnounced) {
                        record.lastSeenTick = nowTicks;
                        record.stopAnnounced = true;
                        if (allowed) {
                            addAction(actions, auto, AutoBroadcastEngine.Kind.STOP,
                                    auto.stopTemplate(), service, boundStation);
                        }
                    }
                }
            }
        }
        // Trains that vanish while marked at-station (unloaded or removed) close
        // their occurrence silently; a later reappearance starts a new one.
        for (String key : keys) {
            if (!key.startsWith(STATE_KEY_PREFIX)) {
                continue;
            }
            int at = key.lastIndexOf('@');
            if (at < STATE_KEY_PREFIX.length()) {
                continue;
            }
            String trainKey = key.substring(STATE_KEY_PREFIX.length(), at);
            if (seenTrainKeys.contains(trainKey)) {
                continue;
            }
            AutoBroadcastState.ServiceState record = state.get(key);
            if (record != null && record.lastSeenTick < nowTicks) {
                record.stopAnnounced = true;
            }
        }
        return actions;
    }

    private static TrainService toService(SimurailTrainPresence train, String boundStation) {
        return new TrainService(
                STATE_KEY_PREFIX + train.key(),
                train.name(),
                "",
                "",
                "",
                boundStation,
                -1L,
                -1L,
                -1L,
                false,
                false,
                false,
                false,
                false);
    }

    private static void addAction(List<AutoBroadcastEngine.Action> actions, AutoSettings auto,
                                  AutoBroadcastEngine.Kind kind, String template,
                                  TrainService service, String boundStation) {
        String text = AutoBroadcastText.render(template, service, boundStation, false);
        if (text == null || text.isBlank()) {
            return;
        }
        actions.add(new AutoBroadcastEngine.Action(kind, text, auto.radius(), auto.volume(), auto.speed()));
    }
}
