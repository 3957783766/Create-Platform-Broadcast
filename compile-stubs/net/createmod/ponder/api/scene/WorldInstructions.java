package net.createmod.ponder.api.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.UnaryOperator;

public interface WorldInstructions {
    void showSection(Selection selection, Direction fade);

    void modifyBlocks(Selection selection, UnaryOperator<BlockState> stateFunction, boolean spawnParticles);
}
