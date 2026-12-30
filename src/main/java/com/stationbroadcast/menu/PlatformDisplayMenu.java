package com.stationbroadcast.menu;

import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.registry.ModMenus;
import com.stationbroadcast.server.BroadcastManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PlatformDisplayMenu extends AbstractContainerMenu {
    private final BlockPos pos;

    public PlatformDisplayMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public PlatformDisplayMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.PLATFORM_DISPLAY.get(), containerId);
        this.pos = pos;
    }

    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        if (player == null) {
            return false;
        }
        Level level = player.level();
        if (!level.isClientSide()
                && (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PlatformDisplayBlockEntity))) {
            return false;
        }
        return player.distanceToSqr(BroadcastManager.speakerWorldPosition(level, pos))
                <= BroadcastManager.MAX_USE_DISTANCE * BroadcastManager.MAX_USE_DISTANCE;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
