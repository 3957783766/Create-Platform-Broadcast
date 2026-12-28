package com.stationbroadcast.server;

import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.config.BoundSpeaker;
import com.stationbroadcast.config.BroadcastServerConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Per-player binding mode started from a broadcast server terminal. While
 * active, right-clicking a speaker binds it to the server (sneak + right-click
 * unbinds it) instead of opening the speaker terminal.
 */
public final class ServerBindingManager {
    private static final long TIMEOUT_MILLIS = 10L * 60L * 1000L;
    private static final Map<UUID, PendingBind> PENDING = new ConcurrentHashMap<>();

    private record PendingBind(BlockPos serverPos, ResourceLocation serverDimension, String group, long expiresAt) {
        PendingBind refresh(String newGroup) {
            return new PendingBind(serverPos, serverDimension, newGroup, System.currentTimeMillis() + TIMEOUT_MILLIS);
        }
    }

    private ServerBindingManager() {
    }

    public static boolean isPending(ServerPlayer player, BlockPos serverPos) {
        PendingBind pending = getValid(player);
        return pending != null && pending.serverPos().equals(serverPos);
    }

    public static boolean toggle(ServerPlayer player, ServerLevel level, BlockPos serverPos, String group) {
        PendingBind current = getValid(player);
        if (current != null && current.serverPos().equals(serverPos)
                && current.serverDimension().equals(level.dimension().location())) {
            PENDING.remove(player.getUUID());
            return false;
        }
        String safeGroup = BroadcastServerConfig.sanitizeGroup(group, BroadcastServerConfig.DEFAULT_GROUP);
        PENDING.put(player.getUUID(), new PendingBind(serverPos.immutable(), level.dimension().location(),
                safeGroup, System.currentTimeMillis() + TIMEOUT_MILLIS));
        return true;
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            PENDING.remove(player.getUUID());
        }
    }

    public static void refreshGroup(ServerPlayer player, BlockPos serverPos, String group) {
        PendingBind current = getValid(player);
        if (current != null && current.serverPos().equals(serverPos)) {
            String safeGroup = BroadcastServerConfig.sanitizeGroup(group, BroadcastServerConfig.DEFAULT_GROUP);
            PENDING.put(player.getUUID(), current.refresh(safeGroup));
        }
    }

    private static PendingBind getValid(ServerPlayer player) {
        if (player == null) {
            return null;
        }
        PendingBind pending = PENDING.get(player.getUUID());
        if (pending == null) {
            return null;
        }
        if (System.currentTimeMillis() >= pending.expiresAt()) {
            PENDING.remove(player.getUUID(), pending);
            return null;
        }
        return pending;
    }

    /**
     * Handles a speaker right-click while binding mode is active.
     *
     * @return true when bind mode consumed the interaction
     */
    public static boolean tryHandleSpeakerUse(ServerPlayer player, BlockPos speakerPos) {
        PendingBind pending = getValid(player);
        if (pending == null) {
            return false;
        }
        MinecraftServer minecraftServer = player.server;
        ServerLevel serverLevel = pending.serverDimension().equals(player.serverLevel().dimension().location())
                ? player.serverLevel()
                : minecraftServer.getLevel(ResourceKey.create(Registries.DIMENSION, pending.serverDimension()));
        if (serverLevel == null) {
            PENDING.remove(player.getUUID());
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_bind_missing").withStyle(ChatFormatting.RED), false);
            return true;
        }
        // Load the server chunk so binding keeps working after walking far away from the server block.
        serverLevel.getChunkAt(pending.serverPos());
        if (!(serverLevel.getBlockEntity(pending.serverPos()) instanceof BroadcastServerBlockEntity server)) {
            PENDING.remove(player.getUUID());
            player.displayClientMessage(
                    Component.translatable("message.stationbroadcast.server_bind_missing").withStyle(ChatFormatting.RED), false);
            return true;
        }
        if (!(player.serverLevel().getBlockEntity(speakerPos) instanceof StationSpeakerBlockEntity)) {
            return false;
        }
        ResourceLocation speakerDim = player.serverLevel().dimension().location();
        BroadcastServerConfig config = server.getConfig();
        String coords = formatCoords(speakerPos);
        boolean changed;
        if (player.isShiftKeyDown()) {
            int index = config.findSpeaker(speakerDim, speakerPos);
            if (index < 0) {
                player.displayClientMessage(
                        Component.translatable("message.stationbroadcast.server_not_bound", coords).withStyle(ChatFormatting.YELLOW), true);
                changed = false;
            } else {
                server.setConfig(config.withSpeakerRemovedAt(index));
                player.displayClientMessage(
                        Component.translatable("message.stationbroadcast.server_unbound", coords).withStyle(ChatFormatting.YELLOW), false);
                changed = true;
            }
        } else {
            int existing = config.findSpeaker(speakerDim, speakerPos);
            if (existing >= 0) {
                server.setConfig(config.withSpeakerGroup(existing, pending.group()));
                player.displayClientMessage(
                        Component.translatable("message.stationbroadcast.server_rebound", coords, pending.group()).withStyle(ChatFormatting.GREEN), false);
                changed = true;
            } else if (config.speakers().size() >= BroadcastServerConfig.MAX_SPEAKERS) {
                player.displayClientMessage(
                        Component.translatable("message.stationbroadcast.server_full", BroadcastServerConfig.MAX_SPEAKERS).withStyle(ChatFormatting.RED), false);
                changed = false;
            } else {
                server.setConfig(config.withSpeakerAdded(new BoundSpeaker(speakerDim, speakerPos, pending.group())));
                player.displayClientMessage(
                        Component.translatable("message.stationbroadcast.server_bound", coords, pending.group()).withStyle(ChatFormatting.GREEN), false);
                changed = true;
            }
        }
        PENDING.put(player.getUUID(), pending.refresh(pending.group()));
        if (changed) {
            BroadcastServerManager.syncToPlayer(player, pending.serverPos(), server, false);
        }
        return true;
    }

    private static String formatCoords(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }
}
