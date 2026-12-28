package com.stationbroadcast.config;

import net.minecraft.nbt.CompoundTag;

/**
 * Automatic train announcement settings for a speaker bound to a Create
 * Railways Navigator station. All values are sanitized on construction, so
 * both NBT/network data and UI edits are clamped consistently.
 */
public record AutoSettings(
        boolean enabled,
        String boundStation,
        String startTemplate,
        String stopTemplate,
        String cancelTemplate,
        String arrivalTemplate,
        int startLeadSeconds,
        int stopLeadSeconds,
        int repeatIntervalSeconds,
        boolean announceDelays,
        boolean announceCancelled,
        boolean announceArrival,
        String lineFilter,
        String trainFilter,
        String platformFilter,
        int radius,
        int volume,
        double speed) {

    public static final String DEFAULT_START_TEMPLATE = "{车次}车次开始检票";
    public static final String DEFAULT_STOP_TEMPLATE = "{车次}车次停止检票";
    public static final String DEFAULT_CANCEL_TEMPLATE = "{车次}已取消";
    public static final String DEFAULT_ARRIVAL_TEMPLATE = "{车次}已到达";

    public static final int MAX_STATION_LENGTH = 256;
    public static final int MAX_TEMPLATE_LENGTH = 256;
    public static final int MAX_FILTER_LENGTH = 128;
    public static final int MIN_START_LEAD_SECONDS = 5;
    public static final int MAX_START_LEAD_SECONDS = 600;
    public static final int MIN_STOP_LEAD_SECONDS = 0;
    public static final int MAX_STOP_LEAD_SECONDS = 600;
    public static final int MAX_REPEAT_INTERVAL_SECONDS = 300;
    private static final int[] RADIUS_OPTIONS = {16, 32, 64, 128};

    public static final AutoSettings DEFAULT = new AutoSettings(
            false,
            "",
            DEFAULT_START_TEMPLATE,
            DEFAULT_STOP_TEMPLATE,
            DEFAULT_CANCEL_TEMPLATE,
            DEFAULT_ARRIVAL_TEMPLATE,
            60,
            10,
            0,
            true,
            true,
            false,
            "",
            "",
            "",
            32,
            80,
            1.0);

    public AutoSettings {
        boundStation = sanitizeLine(boundStation, MAX_STATION_LENGTH);
        startTemplate = sanitizeTemplate(startTemplate, DEFAULT_START_TEMPLATE);
        stopTemplate = sanitizeTemplate(stopTemplate, DEFAULT_STOP_TEMPLATE);
        cancelTemplate = sanitizeTemplate(cancelTemplate, DEFAULT_CANCEL_TEMPLATE);
        arrivalTemplate = sanitizeTemplate(arrivalTemplate, DEFAULT_ARRIVAL_TEMPLATE);
        startLeadSeconds = clamp(startLeadSeconds, MIN_START_LEAD_SECONDS, MAX_START_LEAD_SECONDS);
        stopLeadSeconds = clamp(stopLeadSeconds, MIN_STOP_LEAD_SECONDS, startLeadSeconds);
        repeatIntervalSeconds = clamp(repeatIntervalSeconds, 0, MAX_REPEAT_INTERVAL_SECONDS);
        lineFilter = sanitizeLine(lineFilter, MAX_FILTER_LENGTH);
        trainFilter = sanitizeLine(trainFilter, MAX_FILTER_LENGTH);
        platformFilter = sanitizeLine(platformFilter, MAX_FILTER_LENGTH);
        radius = snapRadius(radius);
        volume = clampVolume(volume);
        speed = clampSpeed(speed);
    }

    private static int snapRadius(int radius) {
        int best = RADIUS_OPTIONS[0];
        int bestDiff = Math.abs(radius - best);
        for (int i = 1; i < RADIUS_OPTIONS.length; i++) {
            int option = RADIUS_OPTIONS[i];
            int diff = Math.abs(radius - option);
            if (diff < bestDiff || (diff == bestDiff && option > best)) {
                best = option;
                bestDiff = diff;
            }
        }
        return best;
    }

    private static int clampVolume(int volume) {
        return Math.max(0, Math.min(100, volume));
    }

    private static double clampSpeed(double speed) {
        if (!Double.isFinite(speed)) {
            return 1.0;
        }
        double clamped = Math.max(0.5, Math.min(2.0, speed));
        return Math.round(clamped * 100.0) / 100.0;
    }

    public static String sanitizeLine(String raw, int maxLength) {
        if (raw == null || raw.isEmpty() || maxLength <= 0) {
            return "";
        }
        StringBuilder out = new StringBuilder(Math.min(raw.length(), maxLength));
        boolean lastSpace = false;
        int i = 0;
        while (i < raw.length() && out.length() < maxLength) {
            int cp = raw.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\r' || cp == '\n' || cp == '\t' || cp == ' ' || cp == '\u3000') {
                if (!lastSpace && out.length() > 0) {
                    out.append(' ');
                    lastSpace = true;
                }
            } else if (!Character.isISOControl(cp)) {
                int need = Character.charCount(cp);
                if (out.length() + need > maxLength) {
                    break;
                }
                out.appendCodePoint(cp);
                lastSpace = false;
            }
        }
        return out.toString().strip();
    }

    private static String sanitizeTemplate(String raw, String fallback) {
        String clean = sanitizeLine(raw, MAX_TEMPLATE_LENGTH);
        return clean.isEmpty() ? fallback : clean;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public AutoSettings withEnabled(boolean value) {
        return new AutoSettings(value, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withBoundStation(String value) {
        return new AutoSettings(enabled, value, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withStartTemplate(String value) {
        return new AutoSettings(enabled, boundStation, value, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withStopTemplate(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, value, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withCancelTemplate(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, value, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withArrivalTemplate(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, value,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withStartLeadSeconds(int value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                value, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withStopLeadSeconds(int value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, value, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withRepeatIntervalSeconds(int value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, value, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withAnnounceDelays(boolean value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, value, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withAnnounceCancelled(boolean value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, value, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withAnnounceArrival(boolean value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, value,
                lineFilter, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withLineFilter(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                value, trainFilter, platformFilter, radius, volume, speed);
    }

    public AutoSettings withTrainFilter(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, value, platformFilter, radius, volume, speed);
    }

    public AutoSettings withPlatformFilter(String value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, value, radius, volume, speed);
    }

    public AutoSettings withRadius(int value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, value, volume, speed);
    }

    public AutoSettings withVolume(int value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, value, speed);
    }

    public AutoSettings withSpeed(double value) {
        return new AutoSettings(enabled, boundStation, startTemplate, stopTemplate, cancelTemplate, arrivalTemplate,
                startLeadSeconds, stopLeadSeconds, repeatIntervalSeconds, announceDelays, announceCancelled, announceArrival,
                lineFilter, trainFilter, platformFilter, radius, volume, value);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Enabled", enabled);
        tag.putString("BoundStation", boundStation);
        tag.putString("StartTemplate", startTemplate);
        tag.putString("StopTemplate", stopTemplate);
        tag.putString("CancelTemplate", cancelTemplate);
        tag.putString("ArrivalTemplate", arrivalTemplate);
        tag.putInt("StartLeadSeconds", startLeadSeconds);
        tag.putInt("StopLeadSeconds", stopLeadSeconds);
        tag.putInt("RepeatIntervalSeconds", repeatIntervalSeconds);
        tag.putBoolean("AnnounceDelays", announceDelays);
        tag.putBoolean("AnnounceCancelled", announceCancelled);
        tag.putBoolean("AnnounceArrival", announceArrival);
        tag.putString("LineFilter", lineFilter);
        tag.putString("TrainFilter", trainFilter);
        tag.putString("PlatformFilter", platformFilter);
        tag.putInt("Radius", radius);
        tag.putInt("Volume", volume);
        tag.putDouble("Speed", speed);
        return tag;
    }

    public static AutoSettings fromNbt(CompoundTag tag) {
        if (tag == null) {
            return DEFAULT;
        }
        AutoSettings d = DEFAULT;
        return new AutoSettings(
                tag.contains("Enabled") ? tag.getBoolean("Enabled") : d.enabled,
                tag.contains("BoundStation") ? tag.getString("BoundStation") : d.boundStation,
                tag.contains("StartTemplate") ? tag.getString("StartTemplate") : d.startTemplate,
                tag.contains("StopTemplate") ? tag.getString("StopTemplate") : d.stopTemplate,
                tag.contains("CancelTemplate") ? tag.getString("CancelTemplate") : d.cancelTemplate,
                tag.contains("ArrivalTemplate") ? tag.getString("ArrivalTemplate") : d.arrivalTemplate,
                tag.contains("StartLeadSeconds") ? tag.getInt("StartLeadSeconds") : d.startLeadSeconds,
                tag.contains("StopLeadSeconds") ? tag.getInt("StopLeadSeconds") : d.stopLeadSeconds,
                tag.contains("RepeatIntervalSeconds") ? tag.getInt("RepeatIntervalSeconds") : d.repeatIntervalSeconds,
                tag.contains("AnnounceDelays") ? tag.getBoolean("AnnounceDelays") : d.announceDelays,
                tag.contains("AnnounceCancelled") ? tag.getBoolean("AnnounceCancelled") : d.announceCancelled,
                tag.contains("AnnounceArrival") ? tag.getBoolean("AnnounceArrival") : d.announceArrival,
                tag.contains("LineFilter") ? tag.getString("LineFilter") : d.lineFilter,
                tag.contains("TrainFilter") ? tag.getString("TrainFilter") : d.trainFilter,
                tag.contains("PlatformFilter") ? tag.getString("PlatformFilter") : d.platformFilter,
                tag.contains("Radius") ? tag.getInt("Radius") : d.radius,
                tag.contains("Volume") ? tag.getInt("Volume") : d.volume,
                tag.contains("Speed") ? tag.getDouble("Speed") : d.speed);
    }
}
