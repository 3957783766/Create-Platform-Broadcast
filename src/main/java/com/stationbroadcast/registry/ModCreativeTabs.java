package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
    public static final CreativeModeTab MAIN = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.stationbroadcast.main"))
                    .icon(() -> new ItemStack(ModItems.STATION_SPEAKER))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.STATION_SPEAKER);
                        output.accept(ModItems.BROADCAST_SERVER);
                        output.accept(ModItems.PLATFORM_DISPLAY);
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register() {
        // Static initializer above performs the actual registration.
    }
}
