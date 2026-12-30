package com.stationbroadcast.display;

import com.stationbroadcast.config.AutoSettings;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Snapshot of everything a platform display screen needs to render. It is
 * replicated from the group origin to every connected screen tile.
 */
public record PlatformDisplayData(
        List<DisplayRow> rows,
        String stationName,
        boolean railwayAvailable,
        boolean oversized,
        String notice) {

    public static final int MAX_ROWS = PlatformDisplayConfig.MAX_ROWS;
    public static final PlatformDisplayData EMPTY =
            new PlatformDisplayData(List.of(), "", false, false, "");

    public static final StreamCodec<RegistryFriendlyByteBuf, PlatformDisplayData> STREAM_CODEC =
            StreamCodec.of(PlatformDisplayData::encode, PlatformDisplayData::decode);

    public PlatformDisplayData {
        rows = normalizeRows(rows);
        stationName = AutoSettings.sanitizeLine(stationName, AutoSettings.MAX_STATION_LENGTH);
        notice = AutoSettings.sanitizeLine(notice, PlatformDisplayConfig.MAX_NOTICE_LENGTH);
    }

    public static PlatformDisplayData empty() {
        return EMPTY;
    }

    private static List<DisplayRow> normalizeRows(List<DisplayRow> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<DisplayRow> copy = new ArrayList<>(Math.min(raw.size(), MAX_ROWS));
        for (DisplayRow row : raw) {
            if (row == null) {
                continue;
            }
            copy.add(row);
            if (copy.size() >= MAX_ROWS) {
                break;
            }
        }
        return List.copyOf(copy);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        ListTag rowList = new ListTag();
        for (DisplayRow row : rows) {
            rowList.add(row.toNbt());
        }
        tag.put("Rows", rowList);
        tag.putString("StationName", stationName);
        tag.putBoolean("RailwayAvailable", railwayAvailable);
        tag.putBoolean("Oversized", oversized);
        tag.putString("Notice", notice);
        return tag;
    }

    public static PlatformDisplayData fromNbt(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return EMPTY;
        }
        List<DisplayRow> rows = new ArrayList<>();
        if (tag.contains("Rows", Tag.TAG_LIST)) {
            ListTag rowList = tag.getList("Rows", Tag.TAG_COMPOUND);
            for (int i = 0; i < rowList.size() && i < MAX_ROWS; i++) {
                rows.add(DisplayRow.fromNbt(rowList.getCompound(i)));
            }
        }
        return new PlatformDisplayData(
                rows,
                tag.getString("StationName"),
                tag.getBoolean("RailwayAvailable"),
                tag.getBoolean("Oversized"),
                tag.getString("Notice"));
    }

    private static void encode(RegistryFriendlyByteBuf buf, PlatformDisplayData data) {
        buf.writeVarInt(data.rows.size());
        for (DisplayRow row : data.rows) {
            row.writeTo(buf);
        }
        buf.writeUtf(data.stationName, AutoSettings.MAX_STATION_LENGTH);
        buf.writeBoolean(data.railwayAvailable);
        buf.writeBoolean(data.oversized);
        buf.writeUtf(data.notice, PlatformDisplayConfig.MAX_NOTICE_LENGTH);
    }

    private static PlatformDisplayData decode(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_ROWS) {
            throw new DecoderException("Invalid display row count: " + count);
        }
        List<DisplayRow> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rows.add(DisplayRow.decode(buf));
        }
        String stationName = buf.readUtf(AutoSettings.MAX_STATION_LENGTH);
        boolean railwayAvailable = buf.readBoolean();
        boolean oversized = buf.readBoolean();
        String notice = buf.readUtf(PlatformDisplayConfig.MAX_NOTICE_LENGTH);
        return new PlatformDisplayData(rows, stationName, railwayAvailable, oversized, notice);
    }
}
