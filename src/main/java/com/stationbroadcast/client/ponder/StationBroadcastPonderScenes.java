package com.stationbroadcast.client.ponder;

import com.stationbroadcast.block.PlatformDisplayBlock;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

final class StationBroadcastPonderScenes {
    private static final int TEXT_DURATION = 90;
    private static final int TEXT_IDLE = 100;

    private StationBroadcastPonderScenes() {
    }

    static void stationSpeaker(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("station_speaker", "Station Speaker");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos speakerPos = util.grid().at(2, 1, 2);
        Selection speaker = util.select().position(speakerPos);
        scene.world().showSection(speaker, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showOutlineWithText(speaker, TEXT_DURATION)
                .text("Right-click a Station Speaker to edit broadcast text, radius, volume, speed, jingles and trigger options.")
                .colored(PonderPalette.GREEN)
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("The server sends the broadcast and each Windows client speaks it aloud with the local Chinese voice.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(speakerPos))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("Install Create Railways Navigator and bind it to a station to announce train boarding, delays and arrivals automatically.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(speakerPos))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("A Broadcast Server can bind the speaker into a group for remote broadcasts and daily schedules.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(speakerPos))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);
        scene.markAsFinished();
    }

    static void broadcastServer(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("broadcast_server", "Broadcast Server");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        Selection row = util.select().fromTo(1, 1, 2, 3, 1, 2);
        Selection server = util.select().position(util.grid().at(2, 1, 2));
        scene.world().showSection(row, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showOutlineWithText(server, TEXT_DURATION)
                .text("Right-click the Broadcast Server to open its console.")
                .colored(PonderPalette.GREEN)
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showOutlineWithText(row, TEXT_DURATION)
                .text("Bind nearby Station Speakers into named groups, then broadcast to a group remotely.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("Up to 8 daily scheduled broadcasts can be configured with custom text and times.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(util.grid().at(2, 1, 2)))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("Linked Platform Displays can sync their station and filter settings from a Broadcast Server binding.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(util.grid().at(2, 1, 2)))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);
        scene.markAsFinished();
    }

    static void platformDisplay(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("platform_display", "Platform Display");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        Selection wall = util.select().fromTo(1, 1, 2, 3, 2, 2);
        BlockPos center = util.grid().at(2, 1, 2);
        scene.world().showSection(wall, Direction.DOWN);
        scene.idle(15);

        scene.overlay().showOutlineWithText(wall, TEXT_DURATION)
                .text("Place Platform Display blocks next to each other to form screens of any rectangular size.")
                .colored(PonderPalette.GREEN)
                .attachKeyFrame()
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("The screen shows upcoming trains from Create Railways Navigator, live check-in status and a scrolling manual notice.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(center))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.overlay().showText(TEXT_DURATION)
                .text("Right-click a display to configure it independently, or sync station and filters from a Broadcast Server binding.")
                .colored(PonderPalette.BLUE)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(center))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);

        scene.world().modifyBlocks(wall, state -> state.setValue(PlatformDisplayBlock.POWERED, true), false);
        scene.effects().indicateRedstone(center);
        scene.overlay().showText(TEXT_DURATION)
                .text("While a train is boarding, the display emits a redstone signal to control doors or indicator lights.")
                .colored(PonderPalette.RED)
                .attachKeyFrame()
                .pointAt(util.vector().centerOf(center))
                .placeNearTarget();
        scene.idle(TEXT_IDLE);
        scene.world().modifyBlocks(wall, state -> state.setValue(PlatformDisplayBlock.POWERED, false), false);
        scene.idle(10);
        scene.markAsFinished();
    }
}
