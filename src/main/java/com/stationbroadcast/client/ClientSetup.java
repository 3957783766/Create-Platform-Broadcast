package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = StationBroadcastMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.STATION_SPEAKER.get(), StationSpeakerScreen::new);
        event.register(ModMenus.BROADCAST_SERVER.get(), BroadcastServerScreen::new);
        event.register(ModMenus.PLATFORM_DISPLAY.get(), PlatformDisplayScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PLATFORM_DISPLAY.get(), PlatformDisplayRenderer::new);
    }
}
