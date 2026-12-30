package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StationBroadcastMod.MOD_ID);

    public static final DeferredItem<BlockItem> STATION_SPEAKER = ITEMS.registerSimpleBlockItem(
            "station_speaker", ModBlocks.STATION_SPEAKER);

    public static final DeferredItem<BlockItem> BROADCAST_SERVER = ITEMS.registerSimpleBlockItem(
            "broadcast_server", ModBlocks.BROADCAST_SERVER);

    public static final DeferredItem<BlockItem> PLATFORM_DISPLAY = ITEMS.registerSimpleBlockItem(
            "platform_display", ModBlocks.PLATFORM_DISPLAY);

    private ModItems() {
    }
}
