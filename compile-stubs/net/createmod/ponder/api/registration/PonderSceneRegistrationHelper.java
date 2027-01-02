package net.createmod.ponder.api.registration;

import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.minecraft.resources.ResourceLocation;

public interface PonderSceneRegistrationHelper<T> {
    StoryBoardEntry addStoryBoard(T component, String schematicPath, PonderStoryBoard storyBoard, ResourceLocation... tags);
}
