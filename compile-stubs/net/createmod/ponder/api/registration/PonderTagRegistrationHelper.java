package net.createmod.ponder.api.registration;

import net.minecraft.resources.ResourceLocation;

public interface PonderTagRegistrationHelper<T> {
    TagBuilder registerTag(ResourceLocation tag);

    void addTagToComponent(T component, ResourceLocation tag);
}
