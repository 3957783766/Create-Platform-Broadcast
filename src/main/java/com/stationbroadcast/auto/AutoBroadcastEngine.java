package com.stationbroadcast.auto;

import com.stationbroadcast.config.AutoSettings;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure decision logic for automatic train announcements. Given the bound
 * station's upcoming services and the current railway time (in ticks), it
 * returns the broadcasts that should be sent right now and updates the
 * persisted per-service state.
 */
public final class AutoBroadcastEngine {

    /** Time after scheduled departure during which a stop check-in is still announced. */
    public static final long STOP_GRACE_TICKS = 200L;
    /** Unseen service states are dropped after this long to keep NBT small. */
    public static final long STATE_TTL_TICKS = 12000L;

    public enum Kind {
        ARRIVAL,
        START,
        STOP,
        CANCEL
    }

    public record Action(Kind kind, String text, int radius, int volume, double speed) {
    }

    private AutoBroadcastEngine() {
    }

    public static List<Action> evaluate(AutoSettings auto, String boundStation, List<TrainService> services,
                                        long nowTicks, AutoBroadcastState state) {
        List<Action> actions = new ArrayList<>();
        if (auto == null || state == null || !auto.enabled()) {
            return actions;
        }
        state.prune(nowTicks, STATE_TTL_TICKS);
        if (services == null || services.isEmpty()) {
            return actions;
        }
        long startLead = auto.startLeadSeconds() * AutoBroadcastText.TICKS_PER_SECOND;
        long stopLead = auto.stopLeadSeconds() * AutoBroadcastText.TICKS_PER_SECOND;
        long repeatTicks = auto.repeatIntervalSeconds() * AutoBroadcastText.TICKS_PER_SECOND;
        for (TrainService service : services) {
            if (service == null || service.key().isEmpty()) {
                continue;
            }
            AutoBroadcastState.ServiceState record = state.getOrCreate(stateKey(service), nowTicks);
            if (record == null) {
                continue;
            }
            record.lastSeenTick = nowTicks;
            if (!AutoBroadcastText.matchesFilters(auto, service)) {
                continue;
            }
            if (service.cancelled()) {
                if (!service.passed() && !record.cancelAnnounced && isWithinCancelWindow(service, nowTicks)) {
                    if (auto.announceCancelled()) {
                        record.cancelAnnounced = true;
                        addAction(actions, auto, Kind.CANCEL, auto.cancelTemplate(), service, boundStation, false);
                    }
                }
                continue;
            }
            long departure = service.departureTicks();
            if (departure < 0 || service.passed()) {
                continue;
            }
            long end = departure + STOP_GRACE_TICKS;
            long startWindowStart = departure - startLead;
            long stopWindowStart = departure - stopLead;
            if (nowTicks > end) {
                record.startAnnounced = true;
                record.stopAnnounced = true;
                continue;
            }
            if (auto.announceArrival() && !record.arrivalAnnounced && !service.originating()
                    && service.arrivalTicks() >= 0 && nowTicks >= service.arrivalTicks()
                    && nowTicks <= end) {
                record.arrivalAnnounced = true;
                addAction(actions, auto, Kind.ARRIVAL, auto.arrivalTemplate(), service, boundStation, false);
            }
            if (nowTicks >= startWindowStart && nowTicks < stopWindowStart) {
                boolean first = !record.startAnnounced;
                boolean repeatDue = repeatTicks > 0 && record.startAnnounced
                        && (nowTicks - record.lastStartTick) >= repeatTicks;
                if (first || repeatDue) {
                    record.startAnnounced = true;
                    record.lastStartTick = nowTicks;
                    addAction(actions, auto, Kind.START, auto.startTemplate(), service, boundStation,
                            auto.announceDelays());
                }
            }
            if (nowTicks >= stopWindowStart && nowTicks <= end && !record.stopAnnounced) {
                record.stopAnnounced = true;
                addAction(actions, auto, Kind.STOP, auto.stopTemplate(), service, boundStation, auto.announceDelays());
            }
        }
        return actions;
    }

    /**
     * CRN rolls a looping train's departure forward by whole cycles while
     * keeping its session id and entry index, so the service key alone would
     * keep old announcement flags forever. The scheduled departure identifies
     * one occurrence; realtime departure is only a fallback because delays
     * must not create a new occurrence.
     */
    private static String stateKey(TrainService service) {
        long occurrence = service.scheduledDepartureTicks() >= 0L
                ? service.scheduledDepartureTicks()
                : service.departureTicks();
        return service.key() + "@" + occurrence;
    }

    private static boolean isWithinCancelWindow(TrainService service, long nowTicks) {
        long departure = service.departureTicks();
        if (departure < 0) {
            return true;
        }
        return nowTicks <= departure + STOP_GRACE_TICKS;
    }

    private static void addAction(List<Action> actions, AutoSettings auto, Kind kind, String template,
                                  TrainService service, String boundStation, boolean appendDelay) {
        String text = AutoBroadcastText.render(template, service, boundStation, appendDelay);
        if (text == null || text.isBlank()) {
            return;
        }
        actions.add(new Action(kind, text, auto.radius(), auto.volume(), auto.speed()));
    }
}
