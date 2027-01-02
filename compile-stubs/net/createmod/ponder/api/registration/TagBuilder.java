package net.createmod.ponder.api.registration;

import net.minecraft.world.level.ItemLike;

public interface TagBuilder {
    TagBuilder title(String title);

    TagBuilder description(String description);

    TagBuilder addToIndex();

    TagBuilder item(ItemLike item, boolean icon, boolean mainItem);

    void register();
}
