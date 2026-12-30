package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, StationBroadcastMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StationSpeakerBlockEntity>> STATION_SPEAKER =
            BLOCK_ENTITIES.register("station_speaker", () -> BlockEntityType.Builder.of(
                    StationSpeakerBlockEntity::new, ModBlocks.STATION_SPEAKER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BroadcastServerBlockEntity>> BROADCAST_SERVER =
            BLOCK_ENTITIES.register("broadcast_server", () -> BlockEntityType.Builder.of(
                    BroadcastServerBlockEntity::new, ModBlocks.BROADCAST_SERVER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlatformDisplayBlockEntity>> PLATFORM_DISPLAY =
            BLOCK_ENTITIES.register("platform_display", () -> BlockEntityType.Builder.of(
                    PlatformDisplayBlockEntity::new, ModBlocks.PLATFORM_DISPLAY.get()).build(null));

    private ModBlockEntities() {
    }
}
