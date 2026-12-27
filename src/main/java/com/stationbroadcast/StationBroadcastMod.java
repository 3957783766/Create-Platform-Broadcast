package com.stationbroadcast;

import com.stationbroadcast.network.ModNetwork;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.registry.ModBlocks;
import com.stationbroadcast.registry.ModCreativeTabs;
import com.stationbroadcast.registry.ModItems;
import com.stationbroadcast.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(StationBroadcastMod.MOD_ID)
public final class StationBroadcastMod {
    public static final String MOD_ID = "stationbroadcast";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public StationBroadcastMod(IEventBus modEventBus) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModNetwork.register(modEventBus);
    }
}
