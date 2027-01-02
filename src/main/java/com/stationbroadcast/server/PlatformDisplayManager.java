package com.stationbroadcast.server;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.auto.SimurailTrainPresence;
import com.stationbroadcast.auto.TrainService;
import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.block.PlatformDisplayBlock;
import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.compat.RailwayNavigatorCompat;
import com.stationbroadcast.compat.RailwaySupport;
import com.stationbroadcast.compat.SimurailCompat;
import com.stationbroadcast.config.AutoSettings;
import com.stationbroadcast.config.BoundSpeaker;
import com.stationbroadcast.config.BroadcastServerConfig;
import com.stationbroadcast.display.DisplayRow;
import com.stationbroadcast.display.PlatformDisplayConfig;
import com.stationbroadcast.display.PlatformDisplayData;
import com.stationbroadcast.display.PlatformDisplayLogic;
import com.stationbroadcast.display.PlatformDisplayShape;
import com.stationbroadcast.network.SyncDisplayConfigS2CPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * Server-side logic of platform display screens: connected group layout,
 * CRN departure data refresh, linked broadcast-server resolution and config sync.
 */
public final class PlatformDisplayManager {
    public static final int REFRESH_INTERVAL_TICKS = 40;
    public static final long DISPLAY_HORIZON_TICKS = 6000L;
    public static final double MAX_USE_DISTANCE = BroadcastManager.MAX_USE_DISTANCE;
    public static final int SCAN_RADIUS = 32;
    public static final int MAX_NEARBY_SERVERS = 16;
    public static final int MAX_GROUP_TILES = 256;

    public static final int STATE_OWN = 0;
    public static final int STATE_LINKED = 1;
    public static final int STATE_LINKED_NO_STATION = 2;
    public static final int STATE_SERVER_MISSING = 3;

    public record ResolvedSource(int state, String station, String lineFilter,
                                 String trainFilter, String platformFilter, String notice) {
        public ResolvedSource {
            state = Math.max(STATE_OWN, Math.min(STATE_SERVER_MISSING, state));
            station = AutoSettings.sanitizeLine(station, AutoSettings.MAX_STATION_LENGTH);
            lineFilter = AutoSettings.sanitizeLine(lineFilter, AutoSettings.MAX_FILTER_LENGTH);
            trainFilter = AutoSettings.sanitizeLine(trainFilter, AutoSettings.MAX_FILTER_LENGTH);
            platformFilter = AutoSettings.sanitizeLine(platformFilter, AutoSettings.MAX_FILTER_LENGTH);
            notice = AutoSettings.sanitizeLine(notice, PlatformDisplayConfig.MAX_NOTICE_LENGTH);
        }
    }

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;

    private PlatformDisplayManager() {
    }

    public static List<BlockPos> connected(ServerLevel level, BlockPos start, Direction facing) {
        if (level == null || start == null || facing == null || facing.getAxis().isVertical()) {
            return List.of();
        }
        BlockState startState = level.getBlockState(start);
        if (!(startState.getBlock() instanceof PlatformDisplayBlock)
                || startState.getValue(PlatformDisplayBlock.FACING) != facing) {
            return List.of();
        }
        Direction right = facing.getCounterClockWise();
        Direction[] directions = {right, right.getOpposite(), Direction.UP, Direction.DOWN};
        List<BlockPos> tiles = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos origin = start.immutable();
        visited.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && tiles.size() < MAX_GROUP_TILES) {
            BlockPos current = queue.poll();
            tiles.add(current);
            for (Direction direction : directions) {
                if (visited.size() >= MAX_GROUP_TILES * 2) {
                    break;
                }
                BlockPos next = current.relative(direction);
                if (!visited.add(next)) {
                    continue;
                }
                if (!level.isLoaded(next)) {
                    continue;
                }
                BlockState state = level.getBlockState(next);
                if (state.getBlock() instanceof PlatformDisplayBlock
                        && state.getValue(PlatformDisplayBlock.FACING) == facing) {
                    queue.add(next);
                }
            }
        }
        return tiles;
    }

    public static PlatformDisplayShape.Layout layoutOf(ServerLevel level, BlockPos pos, BlockState state) {
        if (level == null || pos == null || state == null
                || !(state.getBlock() instanceof PlatformDisplayBlock)) {
            return new PlatformDisplayShape.Layout(0, 0, BlockPos.ZERO, Map.of(), false);
        }
        Direction facing = state.getValue(PlatformDisplayBlock.FACING);
        return PlatformDisplayShape.layout(connected(level, pos, facing), facing);
    }

    private static List<BlockPos> orderedTiles(PlatformDisplayShape.Layout layout) {
        List<BlockPos> ordered = new ArrayList<>(layout.cells().keySet());
        ordered.sort(Comparator
                .comparingInt((BlockPos p) -> layout.cells().get(p).col())
                .thenComparingInt(p -> layout.cells().get(p).row()));
        return ordered;
    }

    /**
     * Recomputes the connected group around {@code pos} and replicates the
     * surviving configuration/snapshot and new geometry to every tile.
     */
    public static void reconcile(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PlatformDisplayBlock)) {
            return;
        }
        PlatformDisplayShape.Layout layout = layoutOf(level, pos, state);
        if (layout.width() <= 0 || layout.height() <= 0) {
            return;
        }
        PlatformDisplayConfig sourceConfig = null;
        PlatformDisplayData sourceData = null;
        for (BlockPos tile : orderedTiles(layout)) {
            if (level.getBlockEntity(tile) instanceof PlatformDisplayBlockEntity display && display.hasConfig()) {
                sourceConfig = display.getConfig();
                sourceData = display.getData();
                break;
            }
        }
        if (sourceConfig == null) {
            sourceConfig = PlatformDisplayConfig.DEFAULT;
        }
        if (sourceData == null) {
            sourceData = PlatformDisplayData.EMPTY;
        }
        BlockPos leaderPos = layout.origin();
        for (Map.Entry<BlockPos, PlatformDisplayShape.Cell> entry : layout.cells().entrySet()) {
            BlockPos tilePos = entry.getKey();
            if (level.getBlockEntity(tilePos) instanceof PlatformDisplayBlockEntity display) {
                PlatformDisplayShape.Cell cell = entry.getValue();
                display.applyGroup(sourceConfig, sourceData, layout.width(), layout.height(),
                        cell.col(), cell.row(), tilePos.equals(leaderPos));
            }
        }
        if (level.getBlockEntity(leaderPos) instanceof PlatformDisplayBlockEntity leader) {
            leader.setLastRefreshGameTime(Long.MIN_VALUE);
        }
    }

    public static void tick(ServerLevel level, BlockPos pos, BlockState state, PlatformDisplayBlockEntity display) {
        if (level == null || pos == null || state == null || display == null) {
            return;
        }
        if (!(state.getBlock() instanceof PlatformDisplayBlock)) {
            return;
        }
        int width = display.getGroupWidth();
        int height = display.getGroupHeight();
        if (width < 1 || height < 1
                || display.getCol() < 0 || display.getCol() >= width
                || display.getRow() < 0 || display.getRow() >= height) {
            reconcile(level, pos);
            return;
        }
        if (!display.isLeader()) {
            return;
        }
        long gameTime = level.getGameTime();
        long last = display.getLastRefreshGameTime();
        if (last != Long.MIN_VALUE && gameTime >= last && gameTime - last < REFRESH_INTERVAL_TICKS) {
            return;
        }
        refreshLeader(level, pos, display);
    }

    public static void refreshLeader(ServerLevel level, BlockPos pos, PlatformDisplayBlockEntity display) {
        if (level == null || pos == null || display == null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PlatformDisplayBlock)) {
            return;
        }
        PlatformDisplayShape.Layout layout = layoutOf(level, pos, state);
        if (layout.width() <= 0 || layout.height() <= 0) {
            return;
        }
        if (!layout.origin().equals(pos)) {
            reconcile(level, pos);
            return;
        }
        display.setLastRefreshGameTime(level.getGameTime());
        PlatformDisplayConfig config = display.getConfig();
        ResolvedSource resolved = resolveSource(level, config);
        boolean crnActive = RailwayNavigatorCompat.isAvailable() && RailwayNavigatorCompat.isActive();
        boolean simurailAvailable = SimurailCompat.isAvailable();
        boolean railwayAvailable = crnActive || simurailAvailable;
        List<DisplayRow> rows = List.of();
        if (config.showTrains() && !resolved.station().isBlank() && railwayAvailable) {
            List<DisplayRow> combined = new ArrayList<>();
            if (crnActive) {
                long now = RailwayNavigatorCompat.currentTime(level.getGameTime());
                List<TrainService> services = RailwayNavigatorCompat.getUpcomingServices(
                        resolved.station(), now, DISPLAY_HORIZON_TICKS);
                combined.addAll(PlatformDisplayLogic.buildRows(config.maxRows(),
                        resolved.lineFilter(), resolved.trainFilter(), resolved.platformFilter(),
                        services, now));
            }
            if (simurailAvailable) {
                List<String> names = new ArrayList<>();
                for (SimurailTrainPresence train : SimurailCompat.observeTrains(level, resolved.station())) {
                    if (train.atStation()) {
                        names.add(train.name());
                    }
                }
                combined.addAll(PlatformDisplayLogic.buildSimurailRows(config.maxRows(),
                        resolved.lineFilter(), resolved.trainFilter(), resolved.platformFilter(), names));
            }
            int limit = Math.max(PlatformDisplayConfig.MIN_ROWS,
                    Math.min(PlatformDisplayConfig.MAX_ROWS, config.maxRows()));
            if (combined.size() > limit) {
                combined = new ArrayList<>(combined.subList(0, limit));
            }
            rows = List.copyOf(combined);
        }
        PlatformDisplayData data = new PlatformDisplayData(rows, resolved.station(),
                railwayAvailable, layout.oversized(), resolved.notice());
        for (Map.Entry<BlockPos, PlatformDisplayShape.Cell> entry : layout.cells().entrySet()) {
            BlockPos tilePos = entry.getKey();
            if (level.getBlockEntity(tilePos) instanceof PlatformDisplayBlockEntity tile) {
                PlatformDisplayShape.Cell cell = entry.getValue();
                tile.applyGroup(config, data, layout.width(), layout.height(),
                        cell.col(), cell.row(), tilePos.equals(pos));
            }
        }
    }

    public static ResolvedSource resolveSource(ServerLevel level, PlatformDisplayConfig config) {
        PlatformDisplayConfig safe = config == null ? PlatformDisplayConfig.DEFAULT : config;
        if (!safe.linkServer()) {
            return new ResolvedSource(STATE_OWN, safe.boundStation(),
                    safe.lineFilter(), safe.trainFilter(), safe.platformFilter(), safe.notice());
        }
        if (level == null || safe.serverPos().equals(BlockPos.ZERO) || !level.isLoaded(safe.serverPos())
                || !(level.getBlockEntity(safe.serverPos()) instanceof BroadcastServerBlockEntity server)) {
            return new ResolvedSource(STATE_SERVER_MISSING, safe.boundStation(),
                    safe.lineFilter(), safe.trainFilter(), safe.platformFilter(), safe.notice());
        }
        BroadcastServerConfig serverConfig = server.getConfig();
        String notice = safe.notice();
        if (notice.isBlank() && !serverConfig.remoteText().isBlank()) {
            notice = AutoSettings.sanitizeLine(serverConfig.remoteText(), PlatformDisplayConfig.MAX_NOTICE_LENGTH);
        }
        for (BoundSpeaker entry : serverConfig.speakers()) {
            if (entry == null) {
                continue;
            }
            ServerLevel speakerLevel = resolveLevel(level, entry);
            if (speakerLevel == null || !speakerLevel.isLoaded(entry.pos())) {
                continue;
            }
            if (!(speakerLevel.getBlockEntity(entry.pos()) instanceof StationSpeakerBlockEntity speaker)) {
                continue;
            }
            AutoSettings auto = speaker.getConfig().auto();
            if (auto == null || auto.boundStation().isBlank()) {
                continue;
            }
            return new ResolvedSource(STATE_LINKED, auto.boundStation(),
                    auto.lineFilter(), auto.trainFilter(), auto.platformFilter(), notice);
        }
        return new ResolvedSource(STATE_LINKED_NO_STATION, safe.boundStation(),
                safe.lineFilter(), safe.trainFilter(), safe.platformFilter(), notice);
    }

    private static ServerLevel resolveLevel(ServerLevel originLevel, BoundSpeaker entry) {
        if (entry == null || entry.dimension() == null) {
            return null;
        }
        if (entry.dimension().equals(originLevel.dimension().location())) {
            return originLevel;
        }
        MinecraftServer minecraftServer = originLevel.getServer();
        if (minecraftServer == null) {
            return null;
        }
        return minecraftServer.getLevel(ResourceKey.create(Registries.DIMENSION, entry.dimension()));
    }

    public static void applyConfigToGroup(ServerLevel level, BlockPos clickedPos, PlatformDisplayConfig config) {
        if (level == null || clickedPos == null) {
            return;
        }
        BlockState state = level.getBlockState(clickedPos);
        if (!(state.getBlock() instanceof PlatformDisplayBlock)) {
            return;
        }
        PlatformDisplayShape.Layout layout = layoutOf(level, clickedPos, state);
        if (layout.width() <= 0 || layout.height() <= 0) {
            return;
        }
        PlatformDisplayConfig safe = config == null ? PlatformDisplayConfig.DEFAULT : config;
        BlockPos leaderPos = layout.origin();
        PlatformDisplayData existing = level.getBlockEntity(leaderPos) instanceof PlatformDisplayBlockEntity leader
                ? leader.getData() : PlatformDisplayData.EMPTY;
        for (Map.Entry<BlockPos, PlatformDisplayShape.Cell> entry : layout.cells().entrySet()) {
            BlockPos tilePos = entry.getKey();
            if (level.getBlockEntity(tilePos) instanceof PlatformDisplayBlockEntity display) {
                PlatformDisplayShape.Cell cell = entry.getValue();
                display.applyGroup(safe, existing, layout.width(), layout.height(),
                        cell.col(), cell.row(), tilePos.equals(leaderPos));
            }
        }
        if (level.getBlockEntity(leaderPos) instanceof PlatformDisplayBlockEntity leader) {
            refreshLeader(level, leaderPos, leader);
        }
    }

    public static void handleSave(ServerPlayer player, BlockPos pos, PlatformDisplayConfig requested) {
        if (player == null || pos == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PlatformDisplayBlockEntity display)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.display_invalid").withStyle(ChatFormatting.RED), false);
            return;
        }
        double distanceSq = player.distanceToSqr(BroadcastManager.speakerWorldPosition(level, pos));
        if (distanceSq > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.display_too_far").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (!display.getConfig().allowNonOp() && !player.hasPermissions(2)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.display_no_permission").withStyle(ChatFormatting.RED), false);
            return;
        }
        PlatformDisplayConfig sanitized = requested == null ? PlatformDisplayConfig.DEFAULT : requested;
        applyConfigToGroup(level, pos, sanitized);
        if (level.getBlockEntity(pos) instanceof PlatformDisplayBlockEntity updated) {
            display = updated;
        }
        syncNearby(level, pos, display, player, true);
        ResolvedSource resolved = resolveSource(level, sanitized);
        LOGGER.info("Platform display config saved at {} in {} by {} (showTrains={}, linkServer={}, serverPos={}, station={}, sourceState={}, maxRows={}, allowNonOp={})",
                pos.toShortString(), level.dimension().location(), player.getGameProfile().getName(),
                sanitized.showTrains(), sanitized.linkServer(), sanitized.serverPos().toShortString(),
                resolved.station(), resolved.state(), sanitized.maxRows(), sanitized.allowNonOp());
    }

    public static List<BlockPos> findNearbyServers(ServerLevel level, BlockPos center, int radius) {
        if (level == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, Math.min(128, radius));
        double radiusSq = (double) safeRadius * (double) safeRadius;
        Set<BlockPos> found = new LinkedHashSet<>();
        int minChunkX = (center.getX() - safeRadius) >> 4;
        int maxChunkX = (center.getX() + safeRadius) >> 4;
        int minChunkZ = (center.getZ() - safeRadius) >> 4;
        int maxChunkZ = (center.getZ() + safeRadius) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof BroadcastServerBlockEntity) {
                        BlockPos serverPos = blockEntity.getBlockPos();
                        if (serverPos.distSqr(center) <= radiusSq) {
                            found.add(serverPos.immutable());
                        }
                    }
                }
            }
        }
        List<BlockPos> result = new ArrayList<>(found);
        result.sort(Comparator.<BlockPos>comparingDouble(pos -> pos.distSqr(center))
                .thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));
        if (result.size() > MAX_NEARBY_SERVERS) {
            result = new ArrayList<>(result.subList(0, MAX_NEARBY_SERVERS));
        }
        return List.copyOf(result);
    }

    private static List<BlockPos> nearbyServersWith(ServerLevel level, BlockPos center, BlockPos configured) {
        List<BlockPos> nearby = new ArrayList<>(findNearbyServers(level, center, SCAN_RADIUS));
        if (configured != null && !configured.equals(BlockPos.ZERO) && !nearby.contains(configured)
                && level.isLoaded(configured)
                && level.getBlockEntity(configured) instanceof BroadcastServerBlockEntity) {
            if (nearby.size() >= MAX_NEARBY_SERVERS) {
                nearby.remove(nearby.size() - 1);
            }
            nearby.add(configured.immutable());
        }
        return List.copyOf(nearby);
    }

    public static void syncToPlayer(ServerPlayer target, BlockPos pos, PlatformDisplayBlockEntity display, boolean afterSave) {
        if (target == null || pos == null || display == null) {
            return;
        }
        if (!((ICommonPacketListener) target.connection).hasChannel(SyncDisplayConfigS2CPayload.TYPE)) {
            return;
        }
        ServerLevel level = target.serverLevel();
        PlatformDisplayConfig config = display.getConfig();
        ResolvedSource resolved = resolveSource(level, config);
        boolean railwayAvailable = RailwaySupport.isActive();
        List<String> stations = railwayAvailable ? RailwaySupport.knownStations(level) : List.of();
        List<BlockPos> nearbyServers = nearbyServersWith(level, pos, config.serverPos());
        try {
            PacketDistributor.sendToPlayer(target, new SyncDisplayConfigS2CPayload(
                    pos, config, afterSave, stations, railwayAvailable, nearbyServers,
                    resolved.state(), resolved.station(), resolved.lineFilter(),
                    resolved.trainFilter(), resolved.platformFilter()));
        } catch (RuntimeException e) {
            LOGGER.warn("Failed to sync display config to {}: {}",
                    target.getGameProfile().getName(), e.toString());
        }
    }

    public static void syncNearby(ServerLevel level, BlockPos pos, PlatformDisplayBlockEntity display,
                                  ServerPlayer initiator, boolean afterSave) {
        if (level == null || pos == null || display == null) {
            return;
        }
        Vec3 center = BroadcastManager.speakerWorldPosition(level, pos);
        boolean initiatorSent = false;
        for (ServerPlayer other : level.players()) {
            if (other != initiator && other.distanceToSqr(center) > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
                continue;
            }
            syncToPlayer(other, pos, display, afterSave && other == initiator);
            if (other == initiator) {
                initiatorSent = true;
            }
        }
        if (initiator != null && !initiatorSent) {
            syncToPlayer(initiator, pos, display, afterSave);
        }
    }
}
