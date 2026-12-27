package net.minecraft.world.level.block.entity;

import com.mojang.datafixers.types.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Compile-time stub only (never packaged). NeoForge widens BlockEntitySupplier to public
 * through its AccessTransformer at runtime, which the unpatched game jars in libs/ do not reflect.
 */
public final class BlockEntityType<T extends BlockEntity> {
    private BlockEntityType() {
    }

    public interface BlockEntitySupplier<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    public static final class Builder<T extends BlockEntity> {
        private Builder() {
        }

        public static <T extends BlockEntity> Builder<T> of(BlockEntitySupplier<? extends T> supplier, Block... blocks) {
            throw new UnsupportedOperationException("compile-time stub");
        }

        public BlockEntityType<T> build(Type<?> type) {
            throw new UnsupportedOperationException("compile-time stub");
        }
    }
}
