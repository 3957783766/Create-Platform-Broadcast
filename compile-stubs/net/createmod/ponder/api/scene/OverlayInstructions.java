package net.createmod.ponder.api.scene;

import net.createmod.ponder.api.element.TextElementBuilder;

public interface OverlayInstructions {
    TextElementBuilder showText(int duration);

    TextElementBuilder showOutlineWithText(Selection selection, int duration);
}
