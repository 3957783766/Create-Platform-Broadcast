package com.stationbroadcast.display;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Calculates how a connected group of platform display blocks maps onto a
 * single virtual screen. Coordinates are relative to the screen's top-left
 * corner as seen from the front: column grows to the viewer's right, row grows
 * downward.
 */
public final class PlatformDisplayShape {
    public static final int MAX_WIDTH = 16;
    public static final int MAX_HEIGHT = 8;
    public static final int MAX_TILES = 128;

    public record Cell(int col, int row) {
    }

    public record Layout(int width, int height, BlockPos origin, Map<BlockPos, Cell> cells, boolean oversized) {
        public Layout {
            origin = origin == null ? BlockPos.ZERO : origin.immutable();
            cells = cells == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(cells));
        }
    }

    private PlatformDisplayShape() {
    }

    public static Layout layout(Collection<BlockPos> tiles, Direction facing) {
        if (tiles == null || tiles.isEmpty()) {
            return new Layout(0, 0, BlockPos.ZERO, Map.of(), false);
        }
        Direction front = facing == null ? Direction.NORTH : facing;
        Direction right = front.getCounterClockWise();
        int minHorizontal = Integer.MAX_VALUE;
        int maxHorizontal = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (BlockPos pos : tiles) {
            if (pos == null) {
                continue;
            }
            int horizontal = horizontal(pos, right);
            minHorizontal = Math.min(minHorizontal, horizontal);
            maxHorizontal = Math.max(maxHorizontal, horizontal);
            minY = Math.min(minY, pos.getY());
            maxY = Math.max(maxY, pos.getY());
        }
        if (minHorizontal == Integer.MAX_VALUE) {
            return new Layout(0, 0, BlockPos.ZERO, Map.of(), false);
        }
        int width = maxHorizontal - minHorizontal + 1;
        int height = maxY - minY + 1;
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        BlockPos origin = null;
        int originCol = Integer.MAX_VALUE;
        int originRow = Integer.MAX_VALUE;
        int tileCount = 0;
        for (BlockPos pos : tiles) {
            if (pos == null) {
                continue;
            }
            int col = horizontal(pos, right) - minHorizontal;
            int row = maxY - pos.getY();
            BlockPos immutable = pos.immutable();
            cells.put(immutable, new Cell(col, row));
            tileCount++;
            if (col < originCol || (col == originCol && row < originRow)) {
                origin = immutable;
                originCol = col;
                originRow = row;
            }
        }
        if (origin == null) {
            origin = BlockPos.ZERO;
        }
        boolean oversized = width > MAX_WIDTH || height > MAX_HEIGHT
                || (long) width * (long) height > MAX_TILES || tileCount > MAX_TILES;
        return new Layout(width, height, origin, cells, oversized);
    }

    private static int horizontal(BlockPos pos, Direction right) {
        return pos.getX() * right.getStepX() + pos.getZ() * right.getStepZ();
    }
}
