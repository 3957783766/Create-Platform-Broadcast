package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StationBroadcastMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stationbroadcast.main"))
                    .icon(() -> new ItemStack(ModItems.STATION_SPEAKER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.STATION_SPEAKER.get());
                        output.accept(ModItems.BROADCAST_SERVER.get());
                        output.accept(ModItems.PLATFORM_DISPLAY.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
