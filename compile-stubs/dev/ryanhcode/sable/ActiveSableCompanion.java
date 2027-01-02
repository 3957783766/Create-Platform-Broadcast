package dev.ryanhcode.sable;

import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Compile-time stub for the subset of Sable's companion API used by the
 * optional compatibility layer. Never packaged.
 */
public class ActiveSableCompanion {
    public Vec3 projectOutOfSubLevel(Level level, Vec3 localPosition) {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public SubLevel getContaining(BlockEntity blockEntity) {
        throw new UnsupportedOperationException("compile-time stub");
    }
}
