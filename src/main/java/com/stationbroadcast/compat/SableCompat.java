package com.stationbroadcast.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.UUID;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Optional bridge to Sable's sub-level API, used to translate a speaker's
 * plot-space position to its real position in the host world when the speaker
 * sits on a moving contraption (for example a Create Aeronautics airship or a
 * Simurail train carriage). Sable types are only touched from the nested Impl
 * class, which is not loaded unless Sable is present.
 */
public final class SableCompat {
    public static final String SABLE_MOD_ID = "sable";
    private static final boolean AVAILABLE = ModList.get().isLoaded(SABLE_MOD_ID);

    private SableCompat() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    public static Vec3 projectToWorld(Level level, Vec3 localPosition) {
        if (!AVAILABLE || level == null || localPosition == null) {
            return localPosition;
        }
        try {
            return Impl.project(level, localPosition);
        } catch (Throwable t) {
            return localPosition;
        }
    }

    /**
     * Unique id of the sub-level containing the block entity, or null when the
     * block entity is not inside a sub-level.
     */
    public static UUID subLevelId(BlockEntity blockEntity) {
        if (!AVAILABLE || blockEntity == null) {
            return null;
        }
        try {
            return Impl.subLevelId(blockEntity);
        } catch (Throwable t) {
            return null;
        }
    }

    private static final class Impl {
        private Impl() {
        }

        private static Vec3 project(Level level, Vec3 localPosition) {
            return Sable.HELPER.projectOutOfSubLevel(level, localPosition);
        }

        private static UUID subLevelId(BlockEntity blockEntity) {
            SubLevel subLevel = Sable.HELPER.getContaining(blockEntity);
            return subLevel == null ? null : subLevel.getUniqueId();
        }
    }
}
