package net.minecraft.world.item;

/** Compile-time stub only (never packaged). Matches NeoForge 21.1 binary layout. */
public class CreativeModeTab {
    private CreativeModeTab() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Builder() {
        }

        public Builder title(net.minecraft.network.chat.Component title) {
            return this;
        }

        public Builder icon(java.util.function.Supplier<ItemStack> icon) {
            return this;
        }

        public Builder displayItems(DisplayItemsGenerator displayItemsGenerator) {
            return this;
        }

        public CreativeModeTab build() {
            return null;
        }
    }

    @FunctionalInterface
    public interface DisplayItemsGenerator {
        void accept(ItemDisplayParameters parameters, Output output);
    }

    public static class ItemDisplayParameters {
    }

    public interface Output {
        void accept(ItemStack stack);

        default void accept(net.minecraft.world.level.ItemLike itemLike) {
            accept(new ItemStack(itemLike));
        }
    }
}
