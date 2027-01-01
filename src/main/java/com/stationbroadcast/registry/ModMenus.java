package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.menu.BroadcastServerMenu;
import com.stationbroadcast.menu.PlatformDisplayMenu;
import com.stationbroadcast.menu.StationSpeakerMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class ModMenus {
    public static final ExtendedScreenHandlerType<StationSpeakerMenu> STATION_SPEAKER = Registry.register(
            BuiltInRegistries.MENU,
            new ResourceLocation(StationBroadcastMod.MOD_ID, "station_speaker"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, buf) -> new StationSpeakerMenu(containerId, inventory, buf.readBlockPos())));

    public static final ExtendedScreenHandlerType<BroadcastServerMenu> BROADCAST_SERVER = Registry.register(
            BuiltInRegistries.MENU,
            new ResourceLocation(StationBroadcastMod.MOD_ID, "broadcast_server"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, buf) -> new BroadcastServerMenu(containerId, inventory, buf.readBlockPos())));

    public static final ExtendedScreenHandlerType<PlatformDisplayMenu> PLATFORM_DISPLAY = Registry.register(
            BuiltInRegistries.MENU,
            new ResourceLocation(StationBroadcastMod.MOD_ID, "platform_display"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, buf) -> new PlatformDisplayMenu(containerId, inventory, buf.readBlockPos())));

    private ModMenus() {
    }

    public static void register() {
        // Static initializers above perform the actual registration.
    }
}
