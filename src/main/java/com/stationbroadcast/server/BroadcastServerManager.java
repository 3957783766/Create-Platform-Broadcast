package com.stationbroadcast.server;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.config.BoundSpeaker;
import com.stationbroadcast.config.BroadcastSchedule;
import com.stationbroadcast.config.BroadcastServerConfig;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.network.BroadcastS2CPayload;
import com.stationbroadcast.network.ModNetwork;
import com.stationbroadcast.network.ServerActionC2SPayload;
import com.stationbroadcast.network.SyncServerConfigS2CPayload;
import com.stationbroadcast.text.BroadcastScript;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;

/**
 * Server-side operations of the broadcast server block: configuration saving,
 * binding actions, remote broadcasts and group resolution.
 */
public final class BroadcastServerManager {
    public static final double MAX_USE_DISTANCE = BroadcastManager.MAX_USE_DISTANCE;
    public static final int SCAN_RADIUS = 24;

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;

    public record BroadcastResult(int matched, int active, int players) {
    }

    private BroadcastServerManager() {
    }

    public static void handleSave(ServerPlayer player, BlockPos pos, BroadcastServerConfig requested) {
        BroadcastServerBlockEntity server = getAccessibleServer(player, pos);
        if (server == null) {
            return;
        }
        BroadcastServerConfig sanitized = normalizeForSave(
                requested == null ? BroadcastServerConfig.DEFAULT : requested);
        server.setConfig(sanitized);
        if (ServerBindingManager.isPending(player, pos)) {
            ServerBindingManager.refreshGroup(player, pos, sanitized.bindGroup());
        }
        syncNearby(player.serverLevel(), pos, server, player, true);
        int enabledSchedules = 0;
        for (BroadcastSchedule schedule : sanitized.schedules()) {
            if (schedule.enabled()) {
                enabledSchedules++;
            }
        }
        LOGGER.info("Broadcast server config saved at {} in {} by {} (speakers={}, bindGroup={}, remoteGroup={}, schedulesEnabled={}, allowNonOp={})",
                pos.toShortString(), player.serverLevel().dimension().location(), player.getGameProfile().getName(),
                sanitized.speakers().size(), sanitized.bindGroup(),
                sanitized.remoteGroup().isEmpty() ? "*" : sanitized.remoteGroup(),
                enabledSchedules, sanitized.allowNonOp());
    }

    private static BroadcastServerConfig normalizeForSave(BroadcastServerConfig config) {
        List<BroadcastSchedule> schedules = new ArrayList<>(config.schedules().size());
        boolean changed = false;
        for (BroadcastSchedule schedule : config.schedules()) {
            if (schedule.enabled() && BroadcastScript.parse(schedule.text()).isEmpty()) {
                schedules.add(schedule.withEnabled(false));
                changed = true;
            } else {
                schedules.add(schedule);
            }
        }
        return changed ? config.withSchedules(schedules) : config;
    }

    public static void handleAction(ServerPlayer player, BlockPos pos, ServerActionC2SPayload.Action action) {
        if (action == null) {
            return;
        }
        BroadcastServerBlockEntity server = getAccessibleServer(player, pos);
        if (server == null) {
            return;
        }
        switch (action) {
            case TOGGLE_BIND -> handleToggleBind(player, pos, server);
            case SCAN_BIND -> handleScanBind(player, pos, server);
            case REMOTE_BROADCAST -> handleRemoteBroadcast(player, pos, server);
            case TRIGGER_BOUND -> handleTriggerBound(player, pos, server);
        }
    }

    private static void handleToggleBind(ServerPlayer player, BlockPos pos, BroadcastServerBlockEntity server) {
        boolean active = ServerBindingManager.toggle(player, player.serverLevel(), pos, server.getConfig().bindGroup());
        if (active) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_bind_on", server.getConfig().bindGroup())
                            .withStyle(ChatFormatting.GREEN), false);
        } else {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_bind_off")
                            .withStyle(ChatFormatting.YELLOW), false);
        }
        syncNearby(player.serverLevel(), pos, server, player, false);
    }

    private static void handleScanBind(ServerPlayer player, BlockPos pos, BroadcastServerBlockEntity server) {
        BroadcastServerConfig config = server.getConfig();
        ServerLevel level = player.serverLevel();
        ResourceLocation dimension = level.dimension().location();
        String group = config.bindGroup();
        double radiusSq = (double) SCAN_RADIUS * (double) SCAN_RADIUS;
        List<BlockPos> candidates = new ArrayList<>();
        int minChunkX = (pos.getX() - SCAN_RADIUS) >> 4;
        int maxChunkX = (pos.getX() + SCAN_RADIUS) >> 4;
        int minChunkZ = (pos.getZ() - SCAN_RADIUS) >> 4;
        int maxChunkZ = (pos.getZ() + SCAN_RADIUS) >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof StationSpeakerBlockEntity speaker)) {
                        continue;
                    }
                    BlockPos speakerPos = speaker.getBlockPos();
                    if (speakerPos.distSqr(pos) > radiusSq) {
                        continue;
                    }
                    if (config.findSpeaker(dimension, speakerPos) >= 0) {
                        continue;
                    }
                    candidates.add(speakerPos.immutable());
                }
            }
        }
        candidates.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));
        BroadcastServerConfig updated = config;
        int added = 0;
        for (BlockPos candidate : candidates) {
            if (updated.findSpeaker(dimension, candidate) >= 0) {
                continue;
            }
            if (updated.speakers().size() >= BroadcastServerConfig.MAX_SPEAKERS) {
                break;
            }
            updated = updated.withSpeakerAdded(new BoundSpeaker(dimension, candidate, group));
            added++;
        }
        if (added > 0) {
            server.setConfig(updated);
        }
        syncNearby(level, pos, server, player, false);
        if (added > 0) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_scan_done", added, group)
                            .withStyle(ChatFormatting.GREEN), false);
            LOGGER.info("Broadcast server scan at {} bound {} speaker(s) to group {} for {}",
                    pos.toShortString(), added, group, player.getGameProfile().getName());
        } else {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_scan_none")
                            .withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static void handleRemoteBroadcast(ServerPlayer player, BlockPos pos, BroadcastServerBlockEntity server) {
        BroadcastServerConfig config = server.getConfig();
        if (BroadcastScript.parse(config.remoteText()).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.empty_text").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (!server.tryStartRemote(player.serverLevel().getGameTime())) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.cooldown").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        BroadcastResult result = broadcastText(player.serverLevel(), pos, server,
                config.remoteText(), config.remoteGroup(), "remote");
        sendResultMessage(player, result, "message.stationbroadcast.server_remote_sent");
        syncNearby(player.serverLevel(), pos, server, player, false);
    }

    private static void handleTriggerBound(ServerPlayer player, BlockPos pos, BroadcastServerBlockEntity server) {
        BroadcastServerConfig config = server.getConfig();
        if (!server.tryStartRemote(player.serverLevel().getGameTime())) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.cooldown").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        BroadcastResult result = triggerOriginal(player.serverLevel(), pos, server,
                config.remoteGroup(), "remote-trigger");
        sendResultMessage(player, result, "message.stationbroadcast.server_trigger_sent");
        syncNearby(player.serverLevel(), pos, server, player, false);
    }

    private static void sendResultMessage(ServerPlayer player, BroadcastResult result, String messageKey) {
        if (result.matched() == 0) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_no_speakers").withStyle(ChatFormatting.YELLOW), false);
        } else if (result.active() == 0) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_no_active_speakers").withStyle(ChatFormatting.YELLOW), true);
        } else {
            player.displayClientMessage(
                    Component.translatable(messageKey, result.active(), result.players()).withStyle(ChatFormatting.GREEN), true);
        }
    }

    /**
     * Broadcasts an arbitrary text through every loaded bound speaker matching
     * the target group. Each player receives at most one copy even if speaker
     * ranges overlap, using the first matching speaker's audio settings.
     */
    public static BroadcastResult broadcastText(ServerLevel originLevel, BlockPos serverPos,
                                               BroadcastServerBlockEntity server, String text,
                                               String targetGroup, String logTag) {
        if (originLevel == null || serverPos == null || server == null) {
            return new BroadcastResult(0, 0, 0);
        }
        if (BroadcastScript.parse(text).isEmpty()) {
            return new BroadcastResult(0, 0, 0);
        }
        BroadcastServerConfig config = server.getConfig();
        List<BoundSpeaker> targets = config.speakersInGroup(targetGroup);
        Set<UUID> sent = new HashSet<>();
        int active = 0;
        int missing = 0;
        for (BoundSpeaker entry : targets) {
            ServerLevel level = resolveLevel(originLevel, entry);
            if (level == null || !level.isLoaded(entry.pos())) {
                missing++;
                continue;
            }
            if (!(level.getBlockEntity(entry.pos()) instanceof StationSpeakerBlockEntity speaker)) {
                missing++;
                continue;
            }
            SpeakerConfig speakerConfig = speaker.getConfig();
            BroadcastS2CPayload payload = new BroadcastS2CPayload(
                    text, speakerConfig.volume(), speakerConfig.speed(),
                    speakerConfig.playStart(), speakerConfig.playEnd());
            sendToPlayers(level, entry.pos(), speakerConfig, payload, sent);
            active++;
        }
        LOGGER.info("Server broadcast ({}) from {}: text=\"{}\", group={}, matched={}, activeSpeakers={}, missing={}, recipients={}",
                logTag, serverPos.toShortString(), text,
                targetGroup == null || targetGroup.isBlank() ? "*" : targetGroup,
                targets.size(), active, missing, sent.size());
        return new BroadcastResult(targets.size(), active, sent.size());
    }

    /**
     * Remotely triggers each bound speaker's own saved manual broadcast, using
     * that speaker's own radius, volume, speed, jingles and trigger cooldown.
     */
    public static BroadcastResult triggerOriginal(ServerLevel originLevel, BlockPos serverPos,
                                                  BroadcastServerBlockEntity server,
                                                  String targetGroup, String logTag) {
        if (originLevel == null || serverPos == null || server == null) {
            return new BroadcastResult(0, 0, 0);
        }
        BroadcastServerConfig config = server.getConfig();
        List<BoundSpeaker> targets = config.speakersInGroup(targetGroup);
        Set<UUID> sent = new HashSet<>();
        int active = 0;
        int missing = 0;
        int cooling = 0;
        for (BoundSpeaker entry : targets) {
            ServerLevel level = resolveLevel(originLevel, entry);
            if (level == null || !level.isLoaded(entry.pos())) {
                missing++;
                continue;
            }
            if (!(level.getBlockEntity(entry.pos()) instanceof StationSpeakerBlockEntity speaker)) {
                missing++;
                continue;
            }
            SpeakerConfig speakerConfig = speaker.getConfig();
            if (BroadcastScript.parse(speakerConfig.text()).isEmpty()) {
                missing++;
                continue;
            }
            if (!speaker.tryStartTrigger(level.getGameTime())) {
                cooling++;
                continue;
            }
            BroadcastS2CPayload payload = new BroadcastS2CPayload(
                    speakerConfig.text(), speakerConfig.volume(), speakerConfig.speed(),
                    speakerConfig.playStart(), speakerConfig.playEnd());
            sendToPlayers(level, entry.pos(), speakerConfig, payload, sent);
            active++;
        }
        LOGGER.info("Server remote trigger ({}) from {}: group={}, matched={}, activeSpeakers={}, missing={}, cooling={}, recipients={}",
                logTag, serverPos.toShortString(),
                targetGroup == null || targetGroup.isBlank() ? "*" : targetGroup,
                targets.size(), active, missing, cooling, sent.size());
        return new BroadcastResult(targets.size(), active, sent.size());
    }

    private static void sendToPlayers(ServerLevel level, BlockPos speakerPos, SpeakerConfig speakerConfig,
                                      BroadcastS2CPayload payload, Set<UUID> alreadySent) {
        Vec3 center = BroadcastManager.speakerWorldPosition(level, speakerPos);
        double radiusSq = (double) speakerConfig.radius() * (double) speakerConfig.radius();
        for (ServerPlayer player : level.players()) {
            if (alreadySent.contains(player.getUUID())) {
                continue;
            }
            if (player.distanceToSqr(center) > radiusSq) {
                continue;
            }
            if (!ServerPlayNetworking.canSend(player, BroadcastS2CPayload.ID)) {
                continue;
            }
            try {
                ModNetwork.send(player, BroadcastS2CPayload.ID, buf -> BroadcastS2CPayload.write(buf, payload));
                alreadySent.add(player.getUUID());
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to send server broadcast to {}: {}",
                        player.getGameProfile().getName(), e.toString());
            }
        }
    }

    private static ServerLevel resolveLevel(ServerLevel originLevel, BoundSpeaker entry) {
        if (entry == null || entry.dimension() == null) {
            return null;
        }
        if (entry.dimension().equals(originLevel.dimension().location())) {
            return originLevel;
        }
        MinecraftServer minecraftServer = originLevel.getServer();
        if (minecraftServer == null) {
            return null;
        }
        return minecraftServer.getLevel(ResourceKey.create(Registries.DIMENSION, entry.dimension()));
    }

    private static BroadcastServerBlockEntity getAccessibleServer(ServerPlayer player, BlockPos pos) {
        if (pos == null) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof BroadcastServerBlockEntity server)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_invalid").withStyle(ChatFormatting.RED), false);
            return null;
        }
        double distanceSq = player.distanceToSqr(BroadcastManager.speakerWorldPosition(level, pos));
        if (distanceSq > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_too_far").withStyle(ChatFormatting.RED), false);
            return null;
        }
        if (!server.getConfig().allowNonOp() && !player.hasPermissions(2)) {
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_no_permission").withStyle(ChatFormatting.RED), false);
            return null;
        }
        return server;
    }

    public static void syncToPlayer(ServerPlayer target, BlockPos pos, BroadcastServerBlockEntity server, boolean afterSave) {
        if (target == null || pos == null || server == null) {
            return;
        }
        if (!ServerPlayNetworking.canSend(target, SyncServerConfigS2CPayload.ID)) {
            return;
        }
        boolean bindingMode = ServerBindingManager.isPending(target, pos);
        try {
            ModNetwork.send(target, SyncServerConfigS2CPayload.ID, buf -> SyncServerConfigS2CPayload.write(buf, new SyncServerConfigS2CPayload(pos, server.getConfig(), afterSave, bindingMode)));
        } catch (RuntimeException e) {
            LOGGER.warn("Failed to sync broadcast server config to {}: {}",
                    target.getGameProfile().getName(), e.toString());
        }
    }

    public static void syncNearby(ServerLevel level, BlockPos pos, BroadcastServerBlockEntity server,
                                  ServerPlayer initiator, boolean afterSave) {
        if (level == null || pos == null || server == null) {
            return;
        }
        Vec3 center = BroadcastManager.speakerWorldPosition(level, pos);
        boolean initiatorSent = false;
        for (ServerPlayer other : level.players()) {
            if (other != initiator && other.distanceToSqr(center) > MAX_USE_DISTANCE * MAX_USE_DISTANCE) {
                continue;
            }
            syncToPlayer(other, pos, server, afterSave && other == initiator);
            if (other == initiator) {
                initiatorSent = true;
            }
        }
        if (initiator != null && !initiatorSent) {
            syncToPlayer(initiator, pos, server, afterSave);
        }
    }
}
