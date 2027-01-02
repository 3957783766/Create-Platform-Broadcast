package net.createmod.ponder.api.registration;

public interface PonderPlugin {
    String getModId();

    default void registerScenes(PonderSceneRegistrationHelper<net.minecraft.resources.ResourceLocation> helper) {
    }

    default void registerTags(PonderTagRegistrationHelper<net.minecraft.resources.ResourceLocation> helper) {
    }
}
