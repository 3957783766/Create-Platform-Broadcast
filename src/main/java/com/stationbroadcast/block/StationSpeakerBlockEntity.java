package com.stationbroadcast.block;

import com.stationbroadcast.auto.AutoBroadcastManager;
import com.stationbroadcast.auto.AutoBroadcastState;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.menu.StationSpeakerMenu;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.server.BroadcastManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class StationSpeakerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int TRIGGER_COOLDOWN_TICKS = 10;
    public static final String AUTO_STATE_TAG = "AutoState";
    public static final String SIMURAIL_AUTO_STATE_TAG = "SimurailAutoState";

    private SpeakerConfig config = SpeakerConfig.DEFAULT;
    private boolean lastRedstonePowered;
    private boolean redstoneInitialized;
    private boolean triggerUsed;
    private long lastTriggerGameTime;
    private AutoBroadcastState autoState = new AutoBroadcastState();
    private AutoBroadcastState simurailAutoState = new AutoBroadcastState();
    private long lastAutoCheckGameTime = Long.MIN_VALUE;

    public StationSpeakerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STATION_SPEAKER.get(), pos, state);
    }

    public SpeakerConfig getConfig() {
        return config;
    }

    public void setConfig(SpeakerConfig newConfig) {
        SpeakerConfig oldConfig = this.config;
        SpeakerConfig sanitized = newConfig == null ? SpeakerConfig.DEFAULT : newConfig;
        if (!oldConfig.auto().boundStation().equals(sanitized.auto().boundStation())) {
            this.autoState.clear();
            this.simurailAutoState.clear();
        }
        this.config = sanitized;
        this.setChanged();
        Level level = this.level;
        if (level != null && !level.isClientSide()) {
            BlockState state = this.getBlockState();
            level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_ALL);
        }
    }

    public AutoBroadcastState getAutoState() {
        return autoState;
    }

    public AutoBroadcastState getSimurailAutoState() {
        return simurailAutoState;
    }

    public long getLastAutoCheckGameTime() {
        return lastAutoCheckGameTime;
    }

    public void setLastAutoCheckGameTime(long gameTime) {
        this.lastAutoCheckGameTime = gameTime;
    }

    public boolean tryStartTrigger(long gameTime) {
        if (triggerUsed && gameTime >= lastTriggerGameTime
                && gameTime - lastTriggerGameTime < TRIGGER_COOLDOWN_TICKS) {
            return false;
        }
        triggerUsed = true;
        lastTriggerGameTime = gameTime;
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StationSpeakerBlockEntity speaker) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean powered = serverLevel.hasNeighborSignal(pos);
        if (!speaker.redstoneInitialized) {
            // First tick after placement/load establishes the baseline; a block
            // that is already powered must not fire until the next rising edge.
            speaker.redstoneInitialized = true;
            speaker.lastRedstonePowered = powered;
        } else if (powered != speaker.lastRedstonePowered) {
            speaker.lastRedstonePowered = powered;
            if (powered && speaker.config.redstoneEnabled()) {
                BroadcastManager.trigger(serverLevel, pos, speaker, null);
            }
        }
        AutoBroadcastManager.tick(serverLevel, pos, speaker);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.config = SpeakerConfig.fromNbt(tag);
        this.autoState = AutoBroadcastState.fromNbt(tag, AUTO_STATE_TAG);
        this.simurailAutoState = AutoBroadcastState.fromNbt(tag, SIMURAIL_AUTO_STATE_TAG);
        this.lastAutoCheckGameTime = Long.MIN_VALUE;
        // Re-establish the redstone baseline on the first tick after loading so
        // chunk reloads never emit a spurious broadcast.
        this.redstoneInitialized = false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.config.writeTo(tag);
        this.autoState.writeTo(tag, AUTO_STATE_TAG);
        this.simurailAutoState.writeTo(tag, SIMURAIL_AUTO_STATE_TAG);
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
        return Component.translatable("container.stationbroadcast.station_speaker");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new StationSpeakerMenu(containerId, inventory, this.getBlockPos());
    }
}
