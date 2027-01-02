package com.simibubi.create.content.trains.signal;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Compile-time stub for Create's single-block edge point fields. Never packaged.
 */
public abstract class SingleBlockEntityEdgePoint extends TrackEdgePoint {
    public ResourceKey<Level> blockEntityDimension;
    public BlockPos blockEntityPos;

    protected SingleBlockEntityEdgePoint() {
    }
}
