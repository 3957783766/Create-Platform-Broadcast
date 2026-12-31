package com.stationbroadcast.block;

import com.mojang.serialization.MapCodec;
import com.stationbroadcast.display.PlatformDisplayConfig;
import com.stationbroadcast.display.PlatformDisplayData;
import com.stationbroadcast.display.PlatformDisplayLogic;
import com.stationbroadcast.menu.PlatformDisplayMenu;
import com.stationbroadcast.registry.ModBlockEntities;
import com.stationbroadcast.server.PlatformDisplayManager;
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

public class PlatformDisplayBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    public static final String CONFIG_TAG = "DisplayConfig";
    public static final String DATA_TAG = "DisplayData";
    public static final String HAS_CONFIG_TAG = "HasConfig";
    public static final String GROUP_WIDTH_TAG = "GroupWidth";
    public static final String GROUP_HEIGHT_TAG = "GroupHeight";
    public static final String COL_TAG = "Col";
    public static final String ROW_TAG = "Row";
    public static final String LEADER_TAG = "IsLeader";

    private PlatformDisplayConfig config = PlatformDisplayConfig.DEFAULT;
    private PlatformDisplayData data = PlatformDisplayData.EMPTY;
    private boolean hasConfig;
    private int groupWidth;
    private int groupHeight;
    private int col;
    private int row;
    private boolean leader;
    private long lastRefreshGameTime = Long.MIN_VALUE;

    public PlatformDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLATFORM_DISPLAY, pos, state);
    }

    public PlatformDisplayConfig getConfig() {
        return config;
    }

    public PlatformDisplayData getData() {
        return data;
    }

    public boolean hasConfig() {
        return hasConfig;
    }

    public int getGroupWidth() {
        return groupWidth;
    }

    public int getGroupHeight() {
        return groupHeight;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public boolean isLeader() {
        return leader;
    }

    public long getLastRefreshGameTime() {
        return lastRefreshGameTime;
    }

    public void setLastRefreshGameTime(long gameTime) {
        this.lastRefreshGameTime = gameTime;
    }

    public void setConfig(PlatformDisplayConfig newConfig) {
        PlatformDisplayConfig sanitized = newConfig == null ? PlatformDisplayConfig.DEFAULT : newConfig;
        if (sanitized.equals(this.config) && hasConfig) {
            return;
        }
        this.config = sanitized;
        this.hasConfig = true;
        this.setChanged();
        Level level = this.level;
        if (level != null && !level.isClientSide()) {
            BlockState state = this.getBlockState();
            level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_ALL);
        }
    }

    public void applyGroup(PlatformDisplayConfig newConfig, PlatformDisplayData newData,
                           int width, int height, int column, int rowIndex, boolean isLeader) {
        PlatformDisplayConfig nextConfig = newConfig == null ? PlatformDisplayConfig.DEFAULT : newConfig;
        PlatformDisplayData nextData = newData == null ? PlatformDisplayData.EMPTY : newData;
        int nextWidth = Math.max(1, width);
        int nextHeight = Math.max(1, height);
        int nextCol = Math.max(0, column);
        int nextRow = Math.max(0, rowIndex);
        boolean changed = !hasConfig
                || !nextConfig.equals(this.config)
                || !nextData.equals(this.data)
                || nextWidth != this.groupWidth
                || nextHeight != this.groupHeight
                || nextCol != this.col
                || nextRow != this.row
                || isLeader != this.leader;
        this.config = nextConfig;
        this.data = nextData;
        this.hasConfig = true;
        this.groupWidth = nextWidth;
        this.groupHeight = nextHeight;
        this.col = nextCol;
        this.row = nextRow;
        this.leader = isLeader;
        if (changed) {
            this.setChanged();
            Level level = this.level;
            if (level != null && !level.isClientSide()) {
                BlockState state = this.getBlockState();
                level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_ALL);
            }
        }
        if (this.level != null && !this.level.isClientSide()) {
            PlatformDisplayBlock.syncPowered(this.level, this.getBlockPos(),
                    PlatformDisplayLogic.hasBoarding(this.data.rows()));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PlatformDisplayBlockEntity display) {
        if (level instanceof ServerLevel serverLevel) {
            PlatformDisplayManager.tick(serverLevel, pos, state, display);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        boolean hasConfigTag = tag.contains(CONFIG_TAG, Tag.TAG_COMPOUND);
        this.hasConfig = tag.getBoolean(HAS_CONFIG_TAG) && hasConfigTag;
        this.config = hasConfigTag
                ? PlatformDisplayConfig.fromNbt(tag.getCompound(CONFIG_TAG))
                : PlatformDisplayConfig.DEFAULT;
        this.data = tag.contains(DATA_TAG, Tag.TAG_COMPOUND)
                ? PlatformDisplayData.fromNbt(tag.getCompound(DATA_TAG))
                : PlatformDisplayData.EMPTY;
        this.groupWidth = Math.max(0, tag.getInt(GROUP_WIDTH_TAG));
        this.groupHeight = Math.max(0, tag.getInt(GROUP_HEIGHT_TAG));
        this.col = Math.max(0, tag.getInt(COL_TAG));
        this.row = Math.max(0, tag.getInt(ROW_TAG));
        this.leader = tag.getBoolean(LEADER_TAG);
        this.lastRefreshGameTime = Long.MIN_VALUE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(CONFIG_TAG, this.config.toNbt());
        tag.put(DATA_TAG, this.data.toNbt());
        tag.putBoolean(HAS_CONFIG_TAG, this.hasConfig);
        tag.putInt(GROUP_WIDTH_TAG, this.groupWidth);
        tag.putInt(GROUP_HEIGHT_TAG, this.groupHeight);
        tag.putInt(COL_TAG, this.col);
        tag.putInt(ROW_TAG, this.row);
        tag.putBoolean(LEADER_TAG, this.leader);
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
        return Component.translatable("container.stationbroadcast.platform_display");
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.getBlockPos();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new PlatformDisplayMenu(containerId, inventory, this.getBlockPos());
    }
}
