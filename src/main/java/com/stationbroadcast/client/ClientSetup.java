package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.client.ponder.PonderSetup;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = StationBroadcastMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private static boolean betaNoticeShown;

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("ponder")) {
            PonderSetup.register();
        }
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

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (betaNoticeShown || !(event.getScreen() instanceof TitleScreen titleScreen)) {
            return;
        }
        String version = BetaNoticeScreen.currentVersion();
        if (!BetaNoticeScreen.isBetaVersion(version)) {
            return;
        }
        betaNoticeShown = true;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (minecraft.screen == titleScreen) {
                minecraft.setScreen(new BetaNoticeScreen(titleScreen, version));
            }
        });
    }
}
