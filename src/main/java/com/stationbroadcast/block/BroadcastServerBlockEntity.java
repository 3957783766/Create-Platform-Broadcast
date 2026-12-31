package com.stationbroadcast.block;

import com.stationbroadcast.config.BroadcastSchedule;
import com.stationbroadcast.config.BroadcastServerConfig;
import com.stationbroadcast.menu.BroadcastServerMenu;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.server.BroadcastServerScheduler;
import java.util.Arrays;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BroadcastServerBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    public static final int REMOTE_COOLDOWN_TICKS = 10;
    public static final String CONFIG_TAG = "ServerConfig";
    public static final String STATE_TAG = "ServerState";

    private BroadcastServerConfig config = BroadcastServerConfig.DEFAULT;
    private final long[] lastFiredScheduleDay = emptyDays();
    private long lastScheduleCheckGameTime = Long.MIN_VALUE;
    private boolean remoteUsed;
    private long lastRemoteGameTime;

    public BroadcastServerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BROADCAST_SERVER, pos, state);
    }

    private static long[] emptyDays() {
        long[] days = new long[BroadcastSchedule.COUNT];
        Arrays.fill(days, Long.MIN_VALUE);
        return days;
    }

    public BroadcastServerConfig getConfig() {
        return config;
    }

    public void setConfig(BroadcastServerConfig newConfig) {
        this.config = newConfig == null ? BroadcastServerConfig.DEFAULT : newConfig;
        this.setChanged();
        Level level = this.level;
        if (level != null && !level.isClientSide()) {
            BlockState state = this.getBlockState();
            level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_ALL);
        }
    }

    public long getLastScheduleCheckGameTime() {
        return lastScheduleCheckGameTime;
    }

    public void setLastScheduleCheckGameTime(long gameTime) {
        this.lastScheduleCheckGameTime = gameTime;
    }

    public long getLastFiredScheduleDay(int index) {
        return index >= 0 && index < lastFiredScheduleDay.length
                ? lastFiredScheduleDay[index] : Long.MIN_VALUE;
    }

    public void setLastFiredScheduleDay(int index, long occurrence) {
        if (index >= 0 && index < lastFiredScheduleDay.length) {
            lastFiredScheduleDay[index] = occurrence;
        }
    }

    public boolean tryStartRemote(long gameTime) {
        if (remoteUsed && gameTime >= lastRemoteGameTime
                && gameTime - lastRemoteGameTime < REMOTE_COOLDOWN_TICKS) {
            return false;
        }
        remoteUsed = true;
        lastRemoteGameTime = gameTime;
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BroadcastServerBlockEntity server) {
        if (level instanceof ServerLevel serverLevel) {
            BroadcastServerScheduler.tick(serverLevel, pos, server);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.config = tag.contains(CONFIG_TAG, Tag.TAG_COMPOUND)
                ? BroadcastServerConfig.fromNbt(tag.getCompound(CONFIG_TAG))
                : BroadcastServerConfig.DEFAULT;
        Arrays.fill(this.lastFiredScheduleDay, Long.MIN_VALUE);
        if (tag.contains(STATE_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag state = tag.getCompound(STATE_TAG);
            long[] days = state.getLongArray("LastDays");
            for (int i = 0; i < this.lastFiredScheduleDay.length && i < days.length; i++) {
                this.lastFiredScheduleDay[i] = days[i];
            }
        }
        this.lastScheduleCheckGameTime = Long.MIN_VALUE;
        this.remoteUsed = false;
        this.lastRemoteGameTime = 0L;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(CONFIG_TAG, this.config.toNbt());
        CompoundTag state = new CompoundTag();
        state.putLongArray("LastDays", this.lastFiredScheduleDay);
        tag.put(STATE_TAG, state);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.stationbroadcast.broadcast_server");
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.getBlockPos();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new BroadcastServerMenu(containerId, inventory, this.getBlockPos());
    }
}
