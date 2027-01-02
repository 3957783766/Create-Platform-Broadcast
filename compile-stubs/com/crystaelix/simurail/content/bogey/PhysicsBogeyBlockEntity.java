package com.crystaelix.simurail.content.bogey;

import java.util.Collections;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Compile-time stub for the subset of Simurail's physics bogey used by the
 * optional integration. Never packaged; the real class comes from Simurail.
 */
public class PhysicsBogeyBlockEntity extends BlockEntity {
    public static final Set<PhysicsBogeyBlockEntity> LOADED_BOGEYS = Collections.emptySet();

    protected PhysicsBogeyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Component getName() {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public Component getDisplayName() {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public PhysicsBogeyGroup getGroup() {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public PhysicsBogeyAxle getAxle(boolean front) {
        throw new UnsupportedOperationException("compile-time stub");
    }

    public double getMovementSpeed() {
        throw new UnsupportedOperationException("compile-time stub");
    }
}
