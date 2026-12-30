package com.stationbroadcast.display;

import com.stationbroadcast.config.AutoSettings;
import io.netty.handler.codec.DecoderException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * One rendered departure row of a platform display screen.
 */
public record DisplayRow(
        String train,
        String destination,
        String platform,
        String time,
        int delayMinutes,
        Status status) {

    public static final int MAX_TRAIN_LENGTH = 64;
    public static final int MAX_DESTINATION_LENGTH = 96;
    public static final int MAX_PLATFORM_LENGTH = 32;
    public static final int MAX_TIME_LENGTH = 16;
    public static final int MAX_DELAY_MINUTES = 9999;
    public static final String EMPTY_VALUE = "—";
    public static final String UNKNOWN_TIME = "--:--";

    public enum Status {
        WAITING,
        BOARDING,
        CHECK_IN_CLOSED,
        DELAYED,
        CANCELLED,
        DEPARTED;

        public static Status byId(int id) {
            Status[] values = values();
            if (id < 0 || id >= values.length) {
                throw new DecoderException("Invalid display status id: " + id);
            }
            return values[id];
        }

        public static Status byName(String name) {
            if (name == null || name.isEmpty()) {
                return WAITING;
            }
            for (Status status : values()) {
                if (status.name().equals(name)) {
                    return status;
                }
            }
            return WAITING;
        }

        public String translationKey() {
            return "display.stationbroadcast.status." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public DisplayRow {
        train = sanitizeField(train, MAX_TRAIN_LENGTH, EMPTY_VALUE);
        destination = sanitizeField(destination, MAX_DESTINATION_LENGTH, EMPTY_VALUE);
        platform = sanitizeField(platform, MAX_PLATFORM_LENGTH, EMPTY_VALUE);
        time = sanitizeField(time, MAX_TIME_LENGTH, UNKNOWN_TIME);
        delayMinutes = Math.max(0, Math.min(MAX_DELAY_MINUTES, delayMinutes));
        status = status == null ? Status.WAITING : status;
    }

    private static String sanitizeField(String raw, int maxLength, String fallback) {
        String clean = AutoSettings.sanitizeLine(raw, maxLength);
        return clean.isEmpty() ? fallback : clean;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Train", train);
        tag.putString("Destination", destination);
        tag.putString("Platform", platform);
        tag.putString("Time", time);
        tag.putInt("DelayMinutes", delayMinutes);
        tag.putString("Status", status.name());
        return tag;
    }

    public static DisplayRow fromNbt(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return new DisplayRow("", "", "", "", 0, Status.WAITING);
        }
        return new DisplayRow(
                tag.getString("Train"),
                tag.getString("Destination"),
                tag.getString("Platform"),
                tag.getString("Time"),
                tag.getInt("DelayMinutes"),
                Status.byName(tag.getString("Status")));
    }

    public void writeTo(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(train, MAX_TRAIN_LENGTH);
        buf.writeUtf(destination, MAX_DESTINATION_LENGTH);
        buf.writeUtf(platform, MAX_PLATFORM_LENGTH);
        buf.writeUtf(time, MAX_TIME_LENGTH);
        buf.writeVarInt(delayMinutes);
        buf.writeVarInt(status.ordinal());
    }

    public static DisplayRow decode(RegistryFriendlyByteBuf buf) {
        String train = buf.readUtf(MAX_TRAIN_LENGTH);
        String destination = buf.readUtf(MAX_DESTINATION_LENGTH);
        String platform = buf.readUtf(MAX_PLATFORM_LENGTH);
        String time = buf.readUtf(MAX_TIME_LENGTH);
        int delayMinutes = buf.readVarInt();
        if (delayMinutes < 0 || delayMinutes > MAX_DELAY_MINUTES) {
            throw new DecoderException("Invalid display delay minutes: " + delayMinutes);
        }
        Status status = Status.byId(buf.readVarInt());
        return new DisplayRow(train, destination, platform, time, delayMinutes, status);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, DisplayRow> STREAM_CODEC =
            StreamCodec.of((buf, row) -> row.writeTo(buf), DisplayRow::decode);
}
