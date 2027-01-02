package net.createmod.ponder.api.element;

import net.createmod.ponder.api.PonderPalette;
import net.minecraft.world.phys.Vec3;

public interface TextElementBuilder {
    TextElementBuilder colored(PonderPalette color);

    TextElementBuilder pointAt(Vec3 target);

    TextElementBuilder text(String text);

    TextElementBuilder placeNearTarget();

    TextElementBuilder attachKeyFrame();
}
