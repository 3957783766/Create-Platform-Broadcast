package com.stationbroadcast.config;

import io.netty.handler.codec.DecoderException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;

/**
 * One daily scheduled broadcast controlled by a broadcast server. Times use
 * the in-game clock in minutes after midnight and are snapped to 5 minutes.
 */
public record BroadcastSchedule(int minutes, String text, String group, boolean enabled) {

    public static final int COUNT = 8;
    public static final int MAX_TEXT_LENGTH = 256;
    public static final int MINUTE_STEP = 5;
    public static final int MINUTES_PER_DAY = 1440;

    public BroadcastSchedule {
        int normalized = Math.floorMod(minutes, MINUTES_PER_DAY);
        minutes = Math.floorMod(Math.round(normalized / (float) MINUTE_STEP) * MINUTE_STEP, MINUTES_PER_DAY);
        text = AutoSettings.sanitizeLine(text, MAX_TEXT_LENGTH);
        group = BroadcastServerConfig.sanitizeGroup(group, "");
    }

    public static BroadcastSchedule empty(int minutes) {
        return new BroadcastSchedule(minutes, "", "", false);
    }

    public BroadcastSchedule withMinutes(int value) {
        return new BroadcastSchedule(value, text, group, enabled);
    }

    public BroadcastSchedule withText(String value) {
        return new BroadcastSchedule(minutes, value, group, enabled);
    }

    public BroadcastSchedule withGroup(String value) {
        return new BroadcastSchedule(minutes, text, value, enabled);
    }

    public BroadcastSchedule withEnabled(boolean value) {
        return new BroadcastSchedule(minutes, text, group, value);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Minutes", minutes);
        tag.putString("Text", text);
        tag.putString("Group", group);
        tag.putBoolean("Enabled", enabled);
        return tag;
    }

    public static BroadcastSchedule fromNbt(CompoundTag tag) {
        if (tag == null) {
            return empty(8 * 60);
        }
        return new BroadcastSchedule(
                tag.contains("Minutes") ? tag.getInt("Minutes") : 8 * 60,
                tag.getString("Text"),
                tag.getString("Group"),
                tag.getBoolean("Enabled"));
    }

    public void writeTo(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(minutes);
        buf.writeUtf(text, MAX_TEXT_LENGTH);
        buf.writeUtf(group, BroadcastServerConfig.MAX_GROUP_LENGTH);
        buf.writeBoolean(enabled);
    }

    public static BroadcastSchedule decode(RegistryFriendlyByteBuf buf) {
        int minutes = buf.readVarInt();
        if (minutes < 0 || minutes >= MINUTES_PER_DAY) {
            throw new DecoderException("Invalid schedule minutes: " + minutes);
        }
        String text = buf.readUtf(MAX_TEXT_LENGTH);
        String group = buf.readUtf(BroadcastServerConfig.MAX_GROUP_LENGTH);
        boolean enabled = buf.readBoolean();
        return new BroadcastSchedule(minutes, text, group, enabled);
    }
}
