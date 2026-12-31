package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModItems {
    public static final BlockItem STATION_SPEAKER = register("station_speaker", ModBlocks.STATION_SPEAKER);
    public static final BlockItem BROADCAST_SERVER = register("broadcast_server", ModBlocks.BROADCAST_SERVER);
    public static final BlockItem PLATFORM_DISPLAY = register("platform_display", ModBlocks.PLATFORM_DISPLAY);

    private ModItems() {
    }

    public static void register() {
        // Static initializers above perform the actual registration.
    }

    private static BlockItem register(String name, Block block) {
        return Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, name),
                new BlockItem(block, new Item.Properties()));
    }
}
