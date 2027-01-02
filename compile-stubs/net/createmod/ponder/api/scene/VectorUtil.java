package net.createmod.ponder.api.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public interface VectorUtil {
    Vec3 centerOf(BlockPos pos);

    Vec3 topOf(BlockPos pos);
}
