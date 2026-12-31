package com.stationbroadcast;

import com.stationbroadcast.network.ModNetwork;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.registry.ModBlocks;
import com.stationbroadcast.registry.ModCreativeTabs;
import com.stationbroadcast.registry.ModItems;
import com.stationbroadcast.registry.ModMenus;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StationBroadcastMod implements ModInitializer {
    public static final String MOD_ID = "stationbroadcast";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModItems.register();
        ModBlockEntities.register();
        ModMenus.register();
        ModCreativeTabs.register();
        ModNetwork.register();
    }
}
