package com.stationbroadcast.network;

import com.stationbroadcast.client.ClientBroadcastPlayer;
import com.stationbroadcast.client.ClientDisplayConfigStore;
import com.stationbroadcast.client.ClientServerConfigStore;
import com.stationbroadcast.client.ClientSpeakerConfigStore;
import com.stationbroadcast.server.BroadcastManager;
import com.stationbroadcast.server.BroadcastServerManager;
import com.stationbroadcast.server.PlatformDisplayManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    public static final String PROTOCOL_VERSION = "4";

    private ModNetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToClient(BroadcastS2CPayload.TYPE, BroadcastS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ClientBroadcastPlayer.handle(payload);
                }));

        registrar.playToClient(SyncSpeakerConfigS2CPayload.TYPE, SyncSpeakerConfigS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ClientSpeakerConfigStore.put(payload.pos(), payload.config(), payload.afterSave(),
                            payload.stations(), payload.railwayAvailable());
                }));

        registrar.playToServer(SaveSpeakerConfigC2SPayload.TYPE, SaveSpeakerConfigC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BroadcastManager.handleSave(player, payload.pos(), payload.config());
                    }
                }));

        registrar.playToServer(TriggerSpeakerC2SPayload.TYPE, TriggerSpeakerC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BroadcastManager.handleManualTrigger(player, payload.pos());
                    }
                }));

        registrar.playToClient(SyncServerConfigS2CPayload.TYPE, SyncServerConfigS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ClientServerConfigStore.put(payload.pos(), payload.config(), payload.afterSave(), payload.bindingMode());
                }));

        registrar.playToServer(SaveServerConfigC2SPayload.TYPE, SaveServerConfigC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BroadcastServerManager.handleSave(player, payload.pos(), payload.config());
                    }
                }));

        registrar.playToServer(ServerActionC2SPayload.TYPE, ServerActionC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BroadcastServerManager.handleAction(player, payload.pos(), payload.action());
                    }
                }));

        registrar.playToClient(SyncDisplayConfigS2CPayload.TYPE, SyncDisplayConfigS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    ClientDisplayConfigStore.put(payload.pos(), payload.config(), payload.afterSave(),
                            payload.stations(), payload.railwayAvailable(), payload.nearbyServers(),
                            payload.sourceState(), payload.resolvedStation(), payload.resolvedLineFilter(),
                            payload.resolvedTrainFilter(), payload.resolvedPlatformFilter());
                }));

        registrar.playToServer(SaveDisplayConfigC2SPayload.TYPE, SaveDisplayConfigC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        PlatformDisplayManager.handleSave(player, payload.pos(), payload.config());
                    }
                }));
    }
}
