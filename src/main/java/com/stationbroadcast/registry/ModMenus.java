package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.menu.BroadcastServerMenu;
import com.stationbroadcast.menu.PlatformDisplayMenu;
import com.stationbroadcast.menu.StationSpeakerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, StationBroadcastMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<StationSpeakerMenu>> STATION_SPEAKER =
            MENUS.register("station_speaker", () -> IMenuTypeExtension.create(StationSpeakerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BroadcastServerMenu>> BROADCAST_SERVER =
            MENUS.register("broadcast_server", () -> IMenuTypeExtension.create(BroadcastServerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PlatformDisplayMenu>> PLATFORM_DISPLAY =
            MENUS.register("platform_display", () -> IMenuTypeExtension.create(PlatformDisplayMenu::new));

    private ModMenus() {
    }
}
