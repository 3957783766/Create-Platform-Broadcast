package com.stationbroadcast.compat;

import dev.ryanhcode.sable.Sable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional bridge to Sable's sub-level API, used to translate a speaker's
 * plot-space position to its real position in the host world when the speaker
 * sits on a moving contraption (for example a Create Aeronautics airship).
 * Sable types are only touched from the nested Impl class, which is not loaded
 * unless Sable is present.
 */
public final class SableCompat {
    public static final String SABLE_MOD_ID = "sable";
    private static final boolean AVAILABLE = FabricLoader.getInstance().isModLoaded(SABLE_MOD_ID);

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

    private static final class Impl {
        private Impl() {
        }

        private static Vec3 project(Level level, Vec3 localPosition) {
            return Sable.HELPER.projectOutOfSubLevel(level, localPosition);
        }
    }
}
