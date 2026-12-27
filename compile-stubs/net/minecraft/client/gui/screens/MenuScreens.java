package net.minecraft.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Compile-time stub only (never packaged). NeoForge widens this nested interface to public
 * through its AccessTransformer at runtime, which the unpatched game jars in libs/ do not reflect.
 */
public final class MenuScreens {
    private MenuScreens() {
    }

    public interface ScreenConstructor<T extends AbstractContainerMenu, U extends Screen & MenuAccess<T>> {
        default void fromPacket(Component title, MenuType<T> menuType, Minecraft minecraft, int windowId) {
        }

        U create(T menu, Inventory inventory, Component title);
    }
}
