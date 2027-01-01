package com.stationbroadcast.server;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.auto.AutoBroadcastEngine;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.compat.RailwayNavigatorCompat;
import com.stationbroadcast.compat.SableCompat;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.network.BroadcastS2CPayload;
import com.stationbroadcast.network.ModNetwork;
import com.stationbroadcast.network.SyncSpeakerConfigS2CPayload;
import com.stationbroadcast.text.BroadcastScript;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;

public final class BroadcastManager {
    public static final double MAX_USE_DISTANCE = 64.0;
    public static final int ERR_EMPTY_TEXT = -1;
    public static final int ERR_COOLDOWN = -2;
    public static final int ERR_INVALID = -3;

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;

    private BroadcastManager() {
    }

    /**
     * Speaker block position in real world coordinates. For a speaker mounted on
     * a Sable sub-level (e.g. a Create Aeronautics airship) the block position is
     * in plot space, so it is projected through the sub-level pose first.
     */
    public static Vec3 speakerWorldPosition(Level level, BlockPos pos) {
        return SableCompat.projectToWorld(level, Vec3.atCenterOf(pos));
    }

    public static void handleSave(ServerPlayer player, BlockPos pos, SpeakerConfig requested) {
        StationSpeakerBlockEntity speaker = getAccessibleSpeaker(player, pos);
        if (speaker == null) {
            return;
        }
        SpeakerConfig sanitized = requested == null ? SpeakerConfig.DEFAULT : requested;
        if (BroadcastScript.parse(sanitized.text()).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.empty_text").withStyle(ChatFormatting.RED), false);
            return;
        }
        speaker.setConfig(sanitized);
        boolean railwayAvailable = RailwayNavigatorCompat.isActive();
        List<String> stations = railwayAvailable ? RailwayNavigatorCompat.knownStations() : List.of();
        Vec3 center = speakerWorldPosition(player.serverLevel(), pos);
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player && other.distanceToSqr(center) > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
                continue;
            }
            if (!ServerPlayNetworking.canSend(other, SyncSpeakerConfigS2CPayload.ID)) {
                continue;
            }
            try {
                ModNetwork.send(other, SyncSpeakerConfigS2CPayload.ID, buf ->
                        SyncSpeakerConfigS2CPayload.write(buf, new SyncSpeakerConfigS2CPayload(pos, speaker.getConfig(), other == player,
                                stations, railwayAvailable)));
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to sync speaker config to {}: {}", other.getGameProfile().getName(), e.toString());
            }
        }
        LOGGER.info("Speaker config saved at {} in {} by {} (radius={}, volume={}, speed={}, autoEnabled={}, station={})",
                pos.toShortString(), player.serverLevel().dimension().location(),
                player.getGameProfile().getName(), sanitized.radius(), sanitized.volume(), sanitized.speed(),
                sanitized.auto().enabled(), sanitized.auto().boundStation());
    }

    public static void handleManualTrigger(ServerPlayer player, BlockPos pos) {
        StationSpeakerBlockEntity speaker = getAccessibleSpeaker(player, pos);
        if (speaker == null) {
            return;
        }
        int result = trigger(player.serverLevel(), pos, speaker, player);
        switch (result) {
            case ERR_EMPTY_TEXT -> player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.empty_text").withStyle(ChatFormatting.RED), false);
            case ERR_COOLDOWN -> player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.cooldown").withStyle(ChatFormatting.YELLOW), false);
            case ERR_INVALID -> player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.invalid_block").withStyle(ChatFormatting.RED), false);
            default -> {
                // Success (including 0 recipients) was already reported by trigger().
            }
        }
    }

    private static StationSpeakerBlockEntity getAccessibleSpeaker(ServerPlayer player, BlockPos pos) {
        if (pos == null) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof StationSpeakerBlockEntity speaker)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.invalid_block").withStyle(ChatFormatting.RED), false);
            return null;
        }
        double distanceSq = player.distanceToSqr(speakerWorldPosition(level, pos));
        if (distanceSq > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.too_far").withStyle(ChatFormatting.RED), false);
            return null;
        }
        if (!speaker.getConfig().allowNonOp() && !player.hasPermissions(2)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.no_permission").withStyle(ChatFormatting.RED), false);
            return null;
        }
        return speaker;
    }

    /**
     * Triggers a broadcast to every online player within the configured radius.
     *
     * @return number of recipients on success, or one of the {@code ERR_*} constants
     */
    public static int trigger(ServerLevel level, BlockPos pos, StationSpeakerBlockEntity speaker, ServerPlayer source) {
        if (level == null || pos == null || speaker == null || !level.isLoaded(pos)) {
            return ERR_INVALID;
        }
        SpeakerConfig config = speaker.getConfig();
        BroadcastScript script = BroadcastScript.parse(config.text());
        if (script.isEmpty()) {
            return ERR_EMPTY_TEXT;
        }
        if (!speaker.tryStartTrigger(level.getGameTime())) {
            return ERR_COOLDOWN;
        }
        BroadcastS2CPayload payload = new BroadcastS2CPayload(
                config.text(), config.volume(), config.speed(), config.playStart(), config.playEnd());
        Vec3 center = speakerWorldPosition(level, pos);
        double radiusSq = (double) config.radius() * (double) config.radius();
        int recipients = 0;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) > radiusSq) {
                continue;
            }
            if (!ServerPlayNetworking.canSend(player, BroadcastS2CPayload.ID)) {
                LOGGER.debug("Skipping {} at {}: client does not advertise the Station Broadcast channel",
                        player.getGameProfile().getName(), pos.toShortString());
                continue;
            }
            try {
                ModNetwork.send(player, BroadcastS2CPayload.ID, buf -> BroadcastS2CPayload.write(buf, payload));
                recipients++;
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to send broadcast to {}: {}",
                        player.getGameProfile().getName(), e.toString());
            }
        }
        String sourceName = source != null ? source.getGameProfile().getName() : "redstone";
        LOGGER.info("Broadcast triggered at {} in {} by {}: radius={}, recipients={}, chars={}, pauses={}ms, volume={}, speed={}",
                pos.toShortString(), level.dimension().location(), sourceName, config.radius(), recipients,
                script.totalChars(), script.totalPauseMillis(), config.volume(), config.speed());
        if (source != null) {
            source.displayClientMessage(
                    Component.translatable("message.stationbroadcast.triggered", recipients).withStyle(ChatFormatting.GREEN), true);
        }
        return recipients;
    }

    /**
     * Sends a server-driven automatic train announcement using independent
     * auto-broadcast audio/radius settings. Does not consume the manual
     * trigger cooldown so automatic and manual broadcasts do not block each other.
     */
    public static int broadcastAuto(ServerLevel level, BlockPos pos, StationSpeakerBlockEntity speaker,
                                    AutoBroadcastEngine.Action action) {
        if (level == null || pos == null || speaker == null || action == null || !level.isLoaded(pos)) {
            return 0;
        }
        BroadcastScript script = BroadcastScript.parse(action.text());
        if (script.isEmpty()) {
            return 0;
        }
        SpeakerConfig config = speaker.getConfig();
        BroadcastS2CPayload payload = new BroadcastS2CPayload(
                action.text(), action.volume(), action.speed(), config.playStart(), config.playEnd());
        Vec3 center = speakerWorldPosition(level, pos);
        double radiusSq = (double) action.radius() * (double) action.radius();
        int recipients = 0;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) > radiusSq) {
                continue;
            }
            if (!ServerPlayNetworking.canSend(player, BroadcastS2CPayload.ID)) {
                continue;
            }
            try {
                ModNetwork.send(player, BroadcastS2CPayload.ID, buf -> BroadcastS2CPayload.write(buf, payload));
                recipients++;
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to send auto broadcast to {}: {}",
                        player.getGameProfile().getName(), e.toString());
            }
        }
        LOGGER.info("Auto broadcast ({}) triggered at {} in {}: text=\"{}\", station={}, radius={}, recipients={}, volume={}, speed={}",
                action.kind(), pos.toShortString(), level.dimension().location(), action.text(),
                config.auto().boundStation(), action.radius(), recipients, action.volume(), action.speed());
        return recipients;
    }
}
