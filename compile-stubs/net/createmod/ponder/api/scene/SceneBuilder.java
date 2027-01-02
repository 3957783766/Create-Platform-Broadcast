package net.createmod.ponder.api.scene;

public interface SceneBuilder {
    void title(String id, String title);

    void configureBasePlate(int offsetX, int offsetZ, int size);

    void showBasePlate();

    WorldInstructions world();

    OverlayInstructions overlay();

    EffectInstructions effects();

    void idle(int ticks);

    void markAsFinished();
}
