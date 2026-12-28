package com.stationbroadcast.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Immutable, self-sanitizing speaker configuration shared by the block entity,
 * the network payloads and the configuration screen.
 */
public record SpeakerConfig(
        String text,
        int radius,
        int volume,
        double speed,
        boolean playStart,
        boolean playEnd,
        boolean redstoneEnabled,
        boolean allowNonOp,
        AutoSettings auto) {

    public static final int MAX_TEXT_LENGTH = 512;
    public static final int MIN_VOLUME = 0;
    public static final int MAX_VOLUME = 100;
    public static final double MIN_SPEED = 0.5;
    public static final double MAX_SPEED = 2.0;
    public static final int[] RADIUS_OPTIONS = {16, 32, 64, 128};

    public static final SpeakerConfig DEFAULT = new SpeakerConfig(
            "各位旅客请注意，开往远方的列车即将进站，请站在安全线以内候车。",
            32, 80, 1.0, true, true, true, true, AutoSettings.DEFAULT);

    public static final StreamCodec<RegistryFriendlyByteBuf, SpeakerConfig> STREAM_CODEC =
            StreamCodec.of(SpeakerConfig::encode, SpeakerConfig::decode);

    public SpeakerConfig {
        text = sanitizeText(text);
        radius = snapRadius(radius);
        volume = clampVolume(volume);
        speed = clampSpeed(speed);
        auto = auto == null ? AutoSettings.DEFAULT : auto;
    }

    public SpeakerConfig(String text, int radius, int volume, double speed,
                         boolean playStart, boolean playEnd, boolean redstoneEnabled, boolean allowNonOp) {
        this(text, radius, volume, speed, playStart, playEnd, redstoneEnabled, allowNonOp, AutoSettings.DEFAULT);
    }

    public static String sanitizeText(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(Math.min(raw.length(), MAX_TEXT_LENGTH));
        int i = 0;
        while (i < raw.length()) {
            int cp = raw.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\r') {
                if (i < raw.length() && raw.charAt(i) == '\n') {
                    i++;
                }
                cp = '\n';
            }
            if (cp == '\n') {
                appendTruncated(out, cp);
            } else if (cp == '\t' || cp == ' ' || cp == '\u3000') {
                appendTruncated(out, ' ');
            } else if (!Character.isISOControl(cp)) {
                appendTruncated(out, cp);
            }
        }
        return out.toString().strip();
    }

    private static void appendTruncated(StringBuilder out, int cp) {
        int need = Character.charCount(cp);
        if (out.length() + need <= MAX_TEXT_LENGTH) {
            out.appendCodePoint(cp);
        }
    }

    public static int snapRadius(int radius) {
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

    public static int nextRadius(int current) {
        int snapped = snapRadius(current);
        for (int i = 0; i < RADIUS_OPTIONS.length; i++) {
            if (RADIUS_OPTIONS[i] == snapped) {
                return RADIUS_OPTIONS[(i + 1) % RADIUS_OPTIONS.length];
            }
        }
        return RADIUS_OPTIONS[0];
    }

    public static int clampVolume(int volume) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, volume));
    }

    public static double clampSpeed(double speed) {
        if (!Double.isFinite(speed)) {
            return 1.0;
        }
        double clamped = Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
        return Math.round(clamped * 100.0) / 100.0;
    }

    public SpeakerConfig withText(String newText) {
        return new SpeakerConfig(newText, radius, volume, speed, playStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withRadius(int newRadius) {
        return new SpeakerConfig(text, newRadius, volume, speed, playStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withVolume(int newVolume) {
        return new SpeakerConfig(text, radius, newVolume, speed, playStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withSpeed(double newSpeed) {
        return new SpeakerConfig(text, radius, volume, newSpeed, playStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withPlayStart(boolean newPlayStart) {
        return new SpeakerConfig(text, radius, volume, speed, newPlayStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withPlayEnd(boolean newPlayEnd) {
        return new SpeakerConfig(text, radius, volume, speed, playStart, newPlayEnd, redstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withRedstoneEnabled(boolean newRedstoneEnabled) {
        return new SpeakerConfig(text, radius, volume, speed, playStart, playEnd, newRedstoneEnabled, allowNonOp, auto);
    }

    public SpeakerConfig withAllowNonOp(boolean newAllowNonOp) {
        return new SpeakerConfig(text, radius, volume, speed, playStart, playEnd, redstoneEnabled, newAllowNonOp, auto);
    }

    public SpeakerConfig withAuto(AutoSettings newAuto) {
        return new SpeakerConfig(text, radius, volume, speed, playStart, playEnd, redstoneEnabled, allowNonOp,
                newAuto == null ? AutoSettings.DEFAULT : newAuto);
    }

    @Override
    public AutoSettings auto() {
        return auto == null ? AutoSettings.DEFAULT : auto;
    }

    public void writeTo(CompoundTag tag) {
        tag.putString("Text", text);
        tag.putInt("Radius", radius);
        tag.putInt("Volume", volume);
        tag.putDouble("Speed", speed);
        tag.putBoolean("PlayStart", playStart);
        tag.putBoolean("PlayEnd", playEnd);
        tag.putBoolean("RedstoneEnabled", redstoneEnabled);
        tag.putBoolean("AllowNonOp", allowNonOp);
        AutoSettings resolvedAuto = auto == null ? AutoSettings.DEFAULT : auto;
        tag.put("Auto", resolvedAuto.toNbt());
    }

    public static SpeakerConfig fromNbt(CompoundTag tag) {
        if (tag == null) {
            return DEFAULT;
        }
        SpeakerConfig d = DEFAULT;
        String text = tag.contains("Text") ? tag.getString("Text") : d.text;
        int radius = tag.contains("Radius") ? tag.getInt("Radius") : d.radius;
        int volume = tag.contains("Volume") ? tag.getInt("Volume") : d.volume;
        double speed = tag.contains("Speed") ? tag.getDouble("Speed") : d.speed;
        boolean playStart = tag.contains("PlayStart") ? tag.getBoolean("PlayStart") : d.playStart;
        boolean playEnd = tag.contains("PlayEnd") ? tag.getBoolean("PlayEnd") : d.playEnd;
        boolean redstoneEnabled = tag.contains("RedstoneEnabled") ? tag.getBoolean("RedstoneEnabled") : d.redstoneEnabled;
        boolean allowNonOp = tag.contains("AllowNonOp") ? tag.getBoolean("AllowNonOp") : d.allowNonOp;
        AutoSettings auto = tag.contains("Auto", 10) ? AutoSettings.fromNbt(tag.getCompound("Auto")) : AutoSettings.DEFAULT;
        return new SpeakerConfig(text, radius, volume, speed, playStart, playEnd, redstoneEnabled, allowNonOp, auto);
    }

    private static void encode(RegistryFriendlyByteBuf buf, SpeakerConfig config) {
        buf.writeUtf(config.text, MAX_TEXT_LENGTH);
        buf.writeVarInt(config.radius);
        buf.writeVarInt(config.volume);
        buf.writeDouble(config.speed);
        buf.writeBoolean(config.playStart);
        buf.writeBoolean(config.playEnd);
        buf.writeBoolean(config.redstoneEnabled);
        buf.writeBoolean(config.allowNonOp);
        AutoSettings a = config.auto == null ? AutoSettings.DEFAULT : config.auto;
        buf.writeBoolean(a.enabled());
        buf.writeUtf(a.boundStation(), AutoSettings.MAX_STATION_LENGTH);
        buf.writeUtf(a.startTemplate(), AutoSettings.MAX_TEMPLATE_LENGTH);
        buf.writeUtf(a.stopTemplate(), AutoSettings.MAX_TEMPLATE_LENGTH);
        buf.writeUtf(a.cancelTemplate(), AutoSettings.MAX_TEMPLATE_LENGTH);
        buf.writeUtf(a.arrivalTemplate(), AutoSettings.MAX_TEMPLATE_LENGTH);
        buf.writeVarInt(a.startLeadSeconds());
        buf.writeVarInt(a.stopLeadSeconds());
        buf.writeVarInt(a.repeatIntervalSeconds());
        buf.writeBoolean(a.announceDelays());
        buf.writeBoolean(a.announceCancelled());
        buf.writeBoolean(a.announceArrival());
        buf.writeUtf(a.lineFilter(), AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(a.trainFilter(), AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(a.platformFilter(), AutoSettings.MAX_FILTER_LENGTH);
        buf.writeVarInt(a.radius());
        buf.writeVarInt(a.volume());
        buf.writeDouble(a.speed());
    }

    private static SpeakerConfig decode(RegistryFriendlyByteBuf buf) {
        SpeakerConfig base = new SpeakerConfig(
                buf.readUtf(MAX_TEXT_LENGTH),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean());
        AutoSettings auto = new AutoSettings(
                buf.readBoolean(),
                buf.readUtf(AutoSettings.MAX_STATION_LENGTH),
                buf.readUtf(AutoSettings.MAX_TEMPLATE_LENGTH),
                buf.readUtf(AutoSettings.MAX_TEMPLATE_LENGTH),
                buf.readUtf(AutoSettings.MAX_TEMPLATE_LENGTH),
                buf.readUtf(AutoSettings.MAX_TEMPLATE_LENGTH),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(AutoSettings.MAX_FILTER_LENGTH),
                buf.readUtf(AutoSettings.MAX_FILTER_LENGTH),
                buf.readUtf(AutoSettings.MAX_FILTER_LENGTH),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble());
        return base.withAuto(auto);
    }
}
