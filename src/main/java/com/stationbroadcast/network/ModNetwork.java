package com.stationbroadcast.network;

import com.stationbroadcast.server.BroadcastManager;
import com.stationbroadcast.server.BroadcastServerManager;
import com.stationbroadcast.server.PlatformDisplayManager;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Channel registration shared by both sides. Clientbound receivers live in
 * {@code com.stationbroadcast.client.ClientSetup} so dedicated servers never
 * touch client-only classes.
 */
public final class ModNetwork {
    public static final String PROTOCOL_VERSION = "4";

    private ModNetwork() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SaveSpeakerConfigC2SPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    SaveSpeakerConfigC2SPayload payload = SaveSpeakerConfigC2SPayload.read(buf);
                    server.execute(() -> BroadcastManager.handleSave(player, payload.pos(), payload.config()));
                });

        ServerPlayNetworking.registerGlobalReceiver(TriggerSpeakerC2SPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    TriggerSpeakerC2SPayload payload = TriggerSpeakerC2SPayload.read(buf);
                    server.execute(() -> BroadcastManager.handleManualTrigger(player, payload.pos()));
                });

        ServerPlayNetworking.registerGlobalReceiver(SaveServerConfigC2SPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    SaveServerConfigC2SPayload payload = SaveServerConfigC2SPayload.read(buf);
                    server.execute(() -> BroadcastServerManager.handleSave(player, payload.pos(), payload.config()));
                });

        ServerPlayNetworking.registerGlobalReceiver(ServerActionC2SPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerActionC2SPayload payload = ServerActionC2SPayload.read(buf);
                    server.execute(() -> BroadcastServerManager.handleAction(player, payload.pos(), payload.action()));
                });

        ServerPlayNetworking.registerGlobalReceiver(SaveDisplayConfigC2SPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    SaveDisplayConfigC2SPayload payload = SaveDisplayConfigC2SPayload.read(buf);
                    server.execute(() -> PlatformDisplayManager.handleSave(player, payload.pos(), payload.config()));
                });
    }

    public static void send(ServerPlayer player, ResourceLocation channel, Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        writer.accept(buf);
        ServerPlayNetworking.send(player, channel, buf);
    }
}
