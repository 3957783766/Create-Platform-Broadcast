package net.createmod.ponder.api.scene;

import net.minecraft.core.BlockPos;

public interface SelectionUtil {
    Selection position(int x, int y, int z);

    Selection position(BlockPos pos);

    Selection fromTo(int x1, int y1, int z1, int x2, int y2, int z2);
}
