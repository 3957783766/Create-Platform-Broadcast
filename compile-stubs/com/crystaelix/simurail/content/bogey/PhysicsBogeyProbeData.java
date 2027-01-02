package com.crystaelix.simurail.content.bogey;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Compile-time stub for Simurail's bogey probe data. Never packaged.
 * Fields deliberately have no initializer so javac never inlines stub constants.
 */
public class PhysicsBogeyProbeData {
    public List<PointData<?>> getPoints() {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public static class PointData<T> {
        public double distance;
        public Vec3 pos;
    }

    public final class StationData extends PointData<Object> {
        public String name;
        public BlockPos blockPos;
        public boolean powered;
    }
}
