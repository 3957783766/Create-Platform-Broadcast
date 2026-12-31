package com.stationbroadcast.network;

import com.stationbroadcast.server.BroadcastManager;
import com.stationbroadcast.server.BroadcastServerManager;
import com.stationbroadcast.server.PlatformDisplayManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Payload registration shared by both sides. Clientbound receivers live in
 * {@code com.stationbroadcast.client.ClientSetup} so dedicated servers never
 * touch client-only classes.
 */
public final class ModNetwork {
    public static final String PROTOCOL_VERSION = "4";

    private ModNetwork() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(BroadcastS2CPayload.TYPE, BroadcastS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncSpeakerConfigS2CPayload.TYPE, SyncSpeakerConfigS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncServerConfigS2CPayload.TYPE, SyncServerConfigS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncDisplayConfigS2CPayload.TYPE, SyncDisplayConfigS2CPayload.STREAM_CODEC);

        PayloadTypeRegistry.playC2S().register(SaveSpeakerConfigC2SPayload.TYPE, SaveSpeakerConfigC2SPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(TriggerSpeakerC2SPayload.TYPE, TriggerSpeakerC2SPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SaveServerConfigC2SPayload.TYPE, SaveServerConfigC2SPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ServerActionC2SPayload.TYPE, ServerActionC2SPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SaveDisplayConfigC2SPayload.TYPE, SaveDisplayConfigC2SPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SaveSpeakerConfigC2SPayload.TYPE,
                (payload, context) -> BroadcastManager.handleSave(context.player(), payload.pos(), payload.config()));

        ServerPlayNetworking.registerGlobalReceiver(TriggerSpeakerC2SPayload.TYPE,
                (payload, context) -> BroadcastManager.handleManualTrigger(context.player(), payload.pos()));

        ServerPlayNetworking.registerGlobalReceiver(SaveServerConfigC2SPayload.TYPE,
                (payload, context) -> BroadcastServerManager.handleSave(context.player(), payload.pos(), payload.config()));

        ServerPlayNetworking.registerGlobalReceiver(ServerActionC2SPayload.TYPE,
                (payload, context) -> BroadcastServerManager.handleAction(context.player(), payload.pos(), payload.action()));

        ServerPlayNetworking.registerGlobalReceiver(SaveDisplayConfigC2SPayload.TYPE,
                (payload, context) -> PlatformDisplayManager.handleSave(context.player(), payload.pos(), payload.config()));
    }
}
