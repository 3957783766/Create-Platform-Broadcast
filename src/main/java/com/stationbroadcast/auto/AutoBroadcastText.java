package com.stationbroadcast.auto;

import com.stationbroadcast.config.AutoSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Token rendering and filter matching for automatic announcements.
 */
public final class AutoBroadcastText {

    public static final String TOKEN_TRAIN = "{车次}";
    public static final String TOKEN_TRAIN_ASCII = "{train}";
    public static final String TOKEN_LINE = "{线路}";
    public static final String TOKEN_LINE_ASCII = "{line}";
    public static final String TOKEN_DESTINATION = "{目的地}";
    public static final String TOKEN_DESTINATION_ASCII = "{destination}";
    public static final String TOKEN_PLATFORM = "{站台}";
    public static final String TOKEN_PLATFORM_ASCII = "{platform}";
    public static final String TOKEN_STATION = "{车站}";
    public static final String TOKEN_STATION_ASCII = "{station}";
    public static final String TOKEN_TIME = "{时间}";
    public static final String TOKEN_TIME_ASCII = "{time}";
    public static final String TOKEN_DELAY = "{晚点}";
    public static final String TOKEN_DELAY_ASCII = "{delay}";

    public static final long TICKS_PER_SECOND = 20L;
    public static final long TICKS_PER_MINUTE = 1200L;
    public static final long TICKS_PER_DAY = 24000L;

    private AutoBroadcastText() {
    }

    public static String trainDisplayName(TrainService service) {
        if (service == null) {
            return "列车";
        }
        if (!service.lineName().isBlank()) {
            return service.lineName();
        }
        if (!service.trainName().isBlank()) {
            return service.trainName();
        }
        return "列车";
    }

    public static String lineText(TrainService service) {
        if (service == null) {
            return "未命名线路";
        }
        if (!service.lineName().isBlank()) {
            return service.lineName();
        }
        return trainDisplayName(service);
    }

    public static long delayMinutes(TrainService service) {
        if (service == null || service.scheduledDepartureTicks() < 0 || service.departureTicks() < 0) {
            return 0;
        }
        long diff = service.departureTicks() - service.scheduledDepartureTicks();
        if (diff < 600L) {
            return 0;
        }
        return (diff + 600L) / TICKS_PER_MINUTE;
    }

    public static String delayText(TrainService service) {
        long minutes = delayMinutes(service);
        return minutes >= 1 ? "晚点" + minutes + "分钟" : "正点";
    }

    public static String formatClock(long ticks) {
        if (ticks < 0) {
            return "未知时间";
        }
        long dayTicks = Math.floorMod(ticks, TICKS_PER_DAY);
        // Minecraft runs 1000 ticks per in-game hour (24000 ticks per day).
        long totalMinutes = dayTicks * 60L / 1000L;
        long hour = (totalMinutes / 60L + 6L) % 24L;
        long minute = totalMinutes % 60L;
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public static String render(String template, TrainService service, String boundStation, boolean appendDelay) {
        if (template == null) {
            return "";
        }
        String safeTemplate = template;
        String station = service == null ? "" : service.stationName();
        if (station.isBlank()) {
            station = boundStation == null ? "" : boundStation;
        }
        String train = trainDisplayName(service);
        String line = lineText(service);
        String destination = service == null || service.destination().isBlank()
                ? "未知目的地" : service.destination();
        String platform = service == null || service.platform().isBlank()
                ? "未知站台" : service.platform();
        String time = formatClock(service == null ? -1L : service.departureTicks());
        String delay = delayText(service);
        String result = safeTemplate
                .replace(TOKEN_TRAIN, train)
                .replace(TOKEN_TRAIN_ASCII, train)
                .replace(TOKEN_LINE, line)
                .replace(TOKEN_LINE_ASCII, line)
                .replace(TOKEN_DESTINATION, destination)
                .replace(TOKEN_DESTINATION_ASCII, destination)
                .replace(TOKEN_PLATFORM, platform)
                .replace(TOKEN_PLATFORM_ASCII, platform)
                .replace(TOKEN_STATION, station == null ? "" : station)
                .replace(TOKEN_STATION_ASCII, station == null ? "" : station)
                .replace(TOKEN_TIME, time)
                .replace(TOKEN_TIME_ASCII, time)
                .replace(TOKEN_DELAY, delay)
                .replace(TOKEN_DELAY_ASCII, delay);
        if (appendDelay && delayMinutes(service) >= 1) {
            boolean hasDelayToken = safeTemplate.contains(TOKEN_DELAY) || safeTemplate.contains(TOKEN_DELAY_ASCII);
            if (!hasDelayToken) {
                result = result + "，晚点" + delayMinutes(service) + "分钟";
            }
        }
        return result.strip();
    }

    public static boolean matchesFilters(AutoSettings auto, TrainService service) {
        if (auto == null || service == null) {
            return false;
        }
        return matchesFilter(auto.lineFilter(), service.lineName())
                && matchesFilter(auto.trainFilter(), service.trainName())
                && matchesFilter(auto.platformFilter(), service.platform());
    }

    public static boolean matchesFilter(String filter, String value) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        String target = value == null ? "" : value.toLowerCase(Locale.ROOT);
        List<String> parts = splitFilter(filter);
        if (parts.isEmpty()) {
            return true;
        }
        for (String raw : parts) {
            if (target.contains(raw)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> splitFilter(String filter) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < filter.length(); i++) {
            char c = filter.charAt(i);
            if (c == ',' || c == '，' || c == '、' || c == ';' || c == '；' || c == '\n') {
                addPart(parts, current);
            } else {
                current.append(c);
            }
        }
        addPart(parts, current);
        return parts;
    }

    private static void addPart(List<String> parts, StringBuilder current) {
        String part = current.toString().strip();
        current.setLength(0);
        if (!part.isEmpty()) {
            parts.add(part.toLowerCase(Locale.ROOT));
        }
    }
}
