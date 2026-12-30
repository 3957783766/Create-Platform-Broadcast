package com.stationbroadcast.display;

import com.stationbroadcast.config.AutoSettings;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Immutable configuration of a platform display screen. All values are
 * sanitized on construction so NBT, network and UI edits stay consistent.
 */
public record PlatformDisplayConfig(
        boolean showTrains,
        boolean linkServer,
        BlockPos serverPos,
        String boundStation,
        String lineFilter,
        String trainFilter,
        String platformFilter,
        String title,
        String subtitle,
        String notice,
        int maxRows,
        boolean allowNonOp) {

    public static final int MAX_TITLE_LENGTH = 48;
    public static final int MAX_SUBTITLE_LENGTH = 48;
    public static final int MAX_NOTICE_LENGTH = 200;
    public static final int MIN_ROWS = 1;
    public static final int MAX_ROWS = 8;
    public static final String DEFAULT_TITLE = "列车到发信息";
    public static final String DEFAULT_SUBTITLE = "PLATFORM DEPARTURE";
    public static final String DEFAULT_NOTICE = "欢迎乘车，请注意站台安全。";

    public static final PlatformDisplayConfig DEFAULT = new PlatformDisplayConfig(
            true, false, BlockPos.ZERO, "", "", "", "",
            DEFAULT_TITLE, DEFAULT_SUBTITLE, DEFAULT_NOTICE, 4, true);

    public static final StreamCodec<RegistryFriendlyByteBuf, PlatformDisplayConfig> STREAM_CODEC =
            StreamCodec.of(PlatformDisplayConfig::encode, PlatformDisplayConfig::decode);

    public PlatformDisplayConfig {
        serverPos = (serverPos == null ? BlockPos.ZERO : serverPos).immutable();
        boundStation = AutoSettings.sanitizeLine(boundStation, AutoSettings.MAX_STATION_LENGTH);
        lineFilter = AutoSettings.sanitizeLine(lineFilter, AutoSettings.MAX_FILTER_LENGTH);
        trainFilter = AutoSettings.sanitizeLine(trainFilter, AutoSettings.MAX_FILTER_LENGTH);
        platformFilter = AutoSettings.sanitizeLine(platformFilter, AutoSettings.MAX_FILTER_LENGTH);
        String cleanTitle = AutoSettings.sanitizeLine(title, MAX_TITLE_LENGTH);
        title = cleanTitle.isEmpty() ? DEFAULT_TITLE : cleanTitle;
        subtitle = AutoSettings.sanitizeLine(subtitle, MAX_SUBTITLE_LENGTH);
        notice = AutoSettings.sanitizeLine(notice, MAX_NOTICE_LENGTH);
        maxRows = Math.max(MIN_ROWS, Math.min(MAX_ROWS, maxRows));
    }

    public PlatformDisplayConfig withShowTrains(boolean value) {
        return new PlatformDisplayConfig(value, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withLinkServer(boolean value) {
        return new PlatformDisplayConfig(showTrains, value, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withServerPos(BlockPos value) {
        return new PlatformDisplayConfig(showTrains, linkServer, value, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withBoundStation(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, value,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withLineFilter(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                value, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withTrainFilter(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, value, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withPlatformFilter(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, value, title, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withTitle(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, value, subtitle, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withSubtitle(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, value, notice, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withNotice(String value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, value, maxRows, allowNonOp);
    }

    public PlatformDisplayConfig withMaxRows(int value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, value, allowNonOp);
    }

    public PlatformDisplayConfig withAllowNonOp(boolean value) {
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, value);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("ShowTrains", showTrains);
        tag.putBoolean("LinkServer", linkServer);
        tag.putIntArray("ServerPos", new int[]{serverPos.getX(), serverPos.getY(), serverPos.getZ()});
        tag.putString("BoundStation", boundStation);
        tag.putString("LineFilter", lineFilter);
        tag.putString("TrainFilter", trainFilter);
        tag.putString("PlatformFilter", platformFilter);
        tag.putString("Title", title);
        tag.putString("Subtitle", subtitle);
        tag.putString("Notice", notice);
        tag.putInt("MaxRows", maxRows);
        tag.putBoolean("AllowNonOp", allowNonOp);
        return tag;
    }

    public static PlatformDisplayConfig fromNbt(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return DEFAULT;
        }
        PlatformDisplayConfig d = DEFAULT;
        BlockPos serverPos = d.serverPos;
        int[] coordinates = tag.getIntArray("ServerPos");
        if (coordinates.length == 3) {
            serverPos = new BlockPos(coordinates[0], coordinates[1], coordinates[2]);
        }
        return new PlatformDisplayConfig(
                tag.contains("ShowTrains") ? tag.getBoolean("ShowTrains") : d.showTrains,
                tag.contains("LinkServer") ? tag.getBoolean("LinkServer") : d.linkServer,
                serverPos,
                tag.contains("BoundStation") ? tag.getString("BoundStation") : d.boundStation,
                tag.contains("LineFilter") ? tag.getString("LineFilter") : d.lineFilter,
                tag.contains("TrainFilter") ? tag.getString("TrainFilter") : d.trainFilter,
                tag.contains("PlatformFilter") ? tag.getString("PlatformFilter") : d.platformFilter,
                tag.contains("Title") ? tag.getString("Title") : d.title,
                tag.contains("Subtitle") ? tag.getString("Subtitle") : d.subtitle,
                tag.contains("Notice") ? tag.getString("Notice") : d.notice,
                tag.contains("MaxRows") ? tag.getInt("MaxRows") : d.maxRows,
                !tag.contains("AllowNonOp") || tag.getBoolean("AllowNonOp"));
    }

    private static void encode(RegistryFriendlyByteBuf buf, PlatformDisplayConfig config) {
        buf.writeBoolean(config.showTrains);
        buf.writeBoolean(config.linkServer);
        buf.writeBlockPos(config.serverPos);
        buf.writeUtf(config.boundStation, AutoSettings.MAX_STATION_LENGTH);
        buf.writeUtf(config.lineFilter, AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(config.trainFilter, AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(config.platformFilter, AutoSettings.MAX_FILTER_LENGTH);
        buf.writeUtf(config.title, MAX_TITLE_LENGTH);
        buf.writeUtf(config.subtitle, MAX_SUBTITLE_LENGTH);
        buf.writeUtf(config.notice, MAX_NOTICE_LENGTH);
        buf.writeVarInt(config.maxRows);
        buf.writeBoolean(config.allowNonOp);
    }

    private static PlatformDisplayConfig decode(RegistryFriendlyByteBuf buf) {
        boolean showTrains = buf.readBoolean();
        boolean linkServer = buf.readBoolean();
        BlockPos serverPos = buf.readBlockPos();
        String boundStation = buf.readUtf(AutoSettings.MAX_STATION_LENGTH);
        String lineFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        String trainFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        String platformFilter = buf.readUtf(AutoSettings.MAX_FILTER_LENGTH);
        String title = buf.readUtf(MAX_TITLE_LENGTH);
        String subtitle = buf.readUtf(MAX_SUBTITLE_LENGTH);
        String notice = buf.readUtf(MAX_NOTICE_LENGTH);
        int maxRows = buf.readVarInt();
        if (maxRows < MIN_ROWS || maxRows > MAX_ROWS) {
            throw new DecoderException("Invalid display max rows: " + maxRows);
        }
        boolean allowNonOp = buf.readBoolean();
        return new PlatformDisplayConfig(showTrains, linkServer, serverPos, boundStation,
                lineFilter, trainFilter, platformFilter, title, subtitle, notice, maxRows, allowNonOp);
    }
}
