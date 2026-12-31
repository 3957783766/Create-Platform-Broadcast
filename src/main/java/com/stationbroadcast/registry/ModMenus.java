package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.menu.BroadcastServerMenu;
import com.stationbroadcast.menu.PlatformDisplayMenu;
import com.stationbroadcast.menu.StationSpeakerMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class ModMenus {
    public static final ExtendedScreenHandlerType<StationSpeakerMenu, BlockPos> STATION_SPEAKER = Registry.register(
            BuiltInRegistries.MENU,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "station_speaker"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, pos) -> new StationSpeakerMenu(containerId, inventory, pos),
                    BlockPos.STREAM_CODEC));

    public static final ExtendedScreenHandlerType<BroadcastServerMenu, BlockPos> BROADCAST_SERVER = Registry.register(
            BuiltInRegistries.MENU,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "broadcast_server"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, pos) -> new BroadcastServerMenu(containerId, inventory, pos),
                    BlockPos.STREAM_CODEC));

    public static final ExtendedScreenHandlerType<PlatformDisplayMenu, BlockPos> PLATFORM_DISPLAY = Registry.register(
            BuiltInRegistries.MENU,
            ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "platform_display"),
            new ExtendedScreenHandlerType<>(
                    (containerId, inventory, pos) -> new PlatformDisplayMenu(containerId, inventory, pos),
                    BlockPos.STREAM_CODEC));

    private ModMenus() {
    }

    public static void register() {
        // Static initializers above perform the actual registration.
    }
}
