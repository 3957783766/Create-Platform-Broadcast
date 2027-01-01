package com.stationbroadcast.client;

import com.stationbroadcast.network.BroadcastS2CPayload;
import com.stationbroadcast.network.SyncDisplayConfigS2CPayload;
import com.stationbroadcast.network.SyncServerConfigS2CPayload;
import com.stationbroadcast.network.SyncSpeakerConfigS2CPayload;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class ClientSetup implements ClientModInitializer {
    private static boolean betaNoticeShown;

    private ClientSetup() {
    }

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.STATION_SPEAKER, StationSpeakerScreen::new);
        MenuScreens.register(ModMenus.BROADCAST_SERVER, BroadcastServerScreen::new);
        MenuScreens.register(ModMenus.PLATFORM_DISPLAY, PlatformDisplayScreen::new);
        BlockEntityRenderers.register(ModBlockEntities.PLATFORM_DISPLAY, PlatformDisplayRenderer::new);

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (betaNoticeShown || !(screen instanceof TitleScreen titleScreen)) {
                return;
            }
            String version = BetaNoticeScreen.currentVersion();
            if (!BetaNoticeScreen.isBetaVersion(version)) {
                return;
            }
            betaNoticeShown = true;
            client.execute(() -> {
                if (client.screen == titleScreen) {
                    client.setScreen(new BetaNoticeScreen(titleScreen, version));
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(BroadcastS2CPayload.ID, (client, handler, buf, responseSender) -> {
            BroadcastS2CPayload payload = BroadcastS2CPayload.read(buf);
            client.execute(() -> ClientBroadcastPlayer.handle(payload));
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncSpeakerConfigS2CPayload.ID, (client, handler, buf, responseSender) -> {
            SyncSpeakerConfigS2CPayload payload = SyncSpeakerConfigS2CPayload.read(buf);
            client.execute(() -> ClientSpeakerConfigStore.put(
                    payload.pos(), payload.config(), payload.afterSave(),
                    payload.stations(), payload.railwayAvailable()));
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncServerConfigS2CPayload.ID, (client, handler, buf, responseSender) -> {
            SyncServerConfigS2CPayload payload = SyncServerConfigS2CPayload.read(buf);
            client.execute(() -> ClientServerConfigStore.put(
                    payload.pos(), payload.config(), payload.afterSave(), payload.bindingMode()));
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncDisplayConfigS2CPayload.ID, (client, handler, buf, responseSender) -> {
            SyncDisplayConfigS2CPayload payload = SyncDisplayConfigS2CPayload.read(buf);
            client.execute(() -> ClientDisplayConfigStore.put(
                    payload.pos(), payload.config(), payload.afterSave(),
                    payload.stations(), payload.railwayAvailable(), payload.nearbyServers(),
                    payload.sourceState(), payload.resolvedStation(), payload.resolvedLineFilter(),
                    payload.resolvedTrainFilter(), payload.resolvedPlatformFilter()));
        });
    }
}
