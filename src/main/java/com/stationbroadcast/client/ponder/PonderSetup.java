package com.stationbroadcast.client.ponder;

import net.createmod.ponder.foundation.PonderIndex;

public final class PonderSetup {
    private PonderSetup() {
    }

    public static void register() {
        PonderIndex.addPlugin(new StationBroadcastPonderPlugin());
    }
}
