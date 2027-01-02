package com.stationbroadcast.display;

import com.stationbroadcast.auto.AutoBroadcastText;
import com.stationbroadcast.auto.TrainService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure departure-board rules: status windows, filtering and row building.
 */
public final class PlatformDisplayLogic {
    public static final long STOP_LEAD_TICKS = 200L;
    public static final long START_LEAD_TICKS = 1200L;
    public static final long DEPARTED_GRACE_TICKS = 200L;

    private static final Comparator<TrainService> SERVICE_ORDER = Comparator
            .comparingLong(TrainService::departureTicks)
            .thenComparing(PlatformDisplayLogic::trainLabel, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(TrainService::key);

    private PlatformDisplayLogic() {
    }

    private static String trainLabel(TrainService service) {
        if (service == null) {
            return "列车";
        }
        if (!service.trainName().isBlank()) {
            return service.trainName();
        }
        if (!service.lineName().isBlank()) {
            return service.lineName();
        }
        return "列车";
    }

    public static DisplayRow.Status status(TrainService service, long nowTicks) {
        if (service == null) {
            return DisplayRow.Status.WAITING;
        }
        if (service.cancelled()) {
            return DisplayRow.Status.CANCELLED;
        }
        long departure = service.departureTicks();
        if (service.passed() || (departure >= 0L && nowTicks > departure)) {
            return DisplayRow.Status.DEPARTED;
        }
        if (departure >= 0L && nowTicks >= departure - STOP_LEAD_TICKS) {
            return DisplayRow.Status.CHECK_IN_CLOSED;
        }
        if (AutoBroadcastText.delayMinutes(service) >= 1L) {
            return DisplayRow.Status.DELAYED;
        }
        if (service.current() || (departure >= 0L && nowTicks >= departure - START_LEAD_TICKS)) {
            return DisplayRow.Status.BOARDING;
        }
        return DisplayRow.Status.WAITING;
    }

    public static List<DisplayRow> buildRows(int maxRows, String lineFilter, String trainFilter,
                                             String platformFilter, List<TrainService> services, long nowTicks) {
        int limit = Math.max(PlatformDisplayConfig.MIN_ROWS, Math.min(PlatformDisplayConfig.MAX_ROWS, maxRows));
        if (services == null || services.isEmpty()) {
            return List.of();
        }
        List<TrainService> candidates = new ArrayList<>();
        for (TrainService service : services) {
            if (service == null) {
                continue;
            }
            long departure = service.departureTicks();
            if (departure < 0L) {
                continue;
            }
            if (service.passed() || nowTicks > departure + DEPARTED_GRACE_TICKS) {
                continue;
            }
            if (!AutoBroadcastText.matchesFilter(lineFilter, service.lineName())
                    || !AutoBroadcastText.matchesFilter(trainFilter, service.trainName())
                    || !AutoBroadcastText.matchesFilter(platformFilter, service.platform())) {
                continue;
            }
            candidates.add(service);
        }
        candidates.sort(SERVICE_ORDER);
        List<DisplayRow> rows = new ArrayList<>(Math.min(limit, candidates.size()));
        for (TrainService service : candidates) {
            if (rows.size() >= limit) {
                break;
            }
            long delay = AutoBroadcastText.delayMinutes(service);
            int delayMinutes = (int) Math.max(0L, Math.min(DisplayRow.MAX_DELAY_MINUTES, delay));
            String destination = service.destination().isBlank() ? DisplayRow.EMPTY_VALUE : service.destination();
            String platform = service.platform().isBlank() ? DisplayRow.EMPTY_VALUE : service.platform();
            String time = service.departureTicks() >= 0L
                    ? AutoBroadcastText.formatClock(service.departureTicks()) : DisplayRow.UNKNOWN_TIME;
            rows.add(new DisplayRow(
                    trainLabel(service),
                    destination,
                    platform,
                    time,
                    delayMinutes,
                    status(service, nowTicks)));
        }
        return List.copyOf(rows);
    }

    /**
     * Rows for Simurail trains currently at the station. Simurail has no
     * timetable, destination or platform, so rows show the train name with
     * placeholder destination/time and a boarding status.
     */
    public static List<DisplayRow> buildSimurailRows(int maxRows, String lineFilter, String trainFilter,
                                                     String platformFilter, List<String> trainNames) {
        int limit = Math.max(PlatformDisplayConfig.MIN_ROWS, Math.min(PlatformDisplayConfig.MAX_ROWS, maxRows));
        if (trainNames == null || trainNames.isEmpty()) {
            return List.of();
        }
        if (!AutoBroadcastText.matchesFilter(lineFilter, "")
                || !AutoBroadcastText.matchesFilter(platformFilter, "")) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (String raw : trainNames) {
            if (raw == null) {
                continue;
            }
            String name = raw.strip();
            if (name.isEmpty()) {
                name = "列车";
            }
            if (!AutoBroadcastText.matchesFilter(trainFilter, name)) {
                continue;
            }
            names.add(name);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        List<DisplayRow> rows = new ArrayList<>(Math.min(limit, names.size()));
        for (String name : names) {
            if (rows.size() >= limit) {
                break;
            }
            rows.add(new DisplayRow(name, DisplayRow.EMPTY_VALUE, DisplayRow.EMPTY_VALUE,
                    DisplayRow.UNKNOWN_TIME, 0, DisplayRow.Status.BOARDING));
        }
        return List.copyOf(rows);
    }

    public static String statusTextKey(DisplayRow.Status status) {
        return (status == null ? DisplayRow.Status.WAITING : status).translationKey();
    }

    public static boolean hasBoarding(List<DisplayRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return false;
        }
        for (DisplayRow row : rows) {
            if (row != null && row.status() == DisplayRow.Status.BOARDING) {
                return true;
            }
        }
        return false;
    }

    public static int statusColor(DisplayRow.Status status) {
        if (status == null) {
            return 0xFF66FF88;
        }
        return switch (status) {
            case WAITING, BOARDING -> 0xFF66FF88;
            case CHECK_IN_CLOSED, CANCELLED -> 0xFFFF6B6B;
            case DELAYED -> 0xFFFFD25A;
            case DEPARTED -> 0xFF8A9AA8;
        };
    }
}
