package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    public static final BlockEntityType<StationSpeakerBlockEntity> STATION_SPEAKER = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "station_speaker"),
            BlockEntityType.Builder.of(StationSpeakerBlockEntity::new, ModBlocks.STATION_SPEAKER).build(null));

    public static final BlockEntityType<BroadcastServerBlockEntity> BROADCAST_SERVER = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "broadcast_server"),
            BlockEntityType.Builder.of(BroadcastServerBlockEntity::new, ModBlocks.BROADCAST_SERVER).build(null));

    public static final BlockEntityType<PlatformDisplayBlockEntity> PLATFORM_DISPLAY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "platform_display"),
            BlockEntityType.Builder.of(PlatformDisplayBlockEntity::new, ModBlocks.PLATFORM_DISPLAY).build(null));

    private ModBlockEntities() {
    }

    public static void register() {
        // Static initializers above perform the actual registration.
    }
}
