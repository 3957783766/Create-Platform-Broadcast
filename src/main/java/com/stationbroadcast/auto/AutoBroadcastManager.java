package com.stationbroadcast.auto;

import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.compat.RailwayNavigatorCompat;
import com.stationbroadcast.compat.SimurailCompat;
import com.stationbroadcast.config.AutoSettings;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.server.BroadcastManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Throttled server-side ticker that queries Create Railways Navigator (and,
 * when installed, Create: Simurail bogey groups) for the bound station and
 * forwards due announcements to BroadcastManager.
 */
public final class AutoBroadcastManager {
    public static final int CHECK_INTERVAL_TICKS = 20;
    public static final long MIN_QUERY_HORIZON_TICKS = 1200L;

    private AutoBroadcastManager() {
    }

    public static void tick(ServerLevel level, BlockPos pos, StationSpeakerBlockEntity speaker) {
        if (level == null || pos == null || speaker == null) {
            return;
        }
        SpeakerConfig config = speaker.getConfig();
        AutoSettings auto = config.auto();
        if (!auto.enabled() || auto.boundStation().isBlank()) {
            return;
        }
        long gameTime = level.getGameTime();
        long lastCheck = speaker.getLastAutoCheckGameTime();
        if (lastCheck != Long.MIN_VALUE && gameTime >= lastCheck
                && gameTime - lastCheck < CHECK_INTERVAL_TICKS) {
            return;
        }
        speaker.setLastAutoCheckGameTime(gameTime);
        boolean crnActive = RailwayNavigatorCompat.isAvailable() && RailwayNavigatorCompat.isActive();
        boolean simurailAvailable = SimurailCompat.isAvailable();
        if (!crnActive && !simurailAvailable) {
            return;
        }
        List<AutoBroadcastEngine.Action> actions = new ArrayList<>();
        if (crnActive) {
            long now = RailwayNavigatorCompat.currentTime(gameTime);
            long maxLead = Math.max(auto.startLeadSeconds(), auto.stopLeadSeconds())
                    * AutoBroadcastText.TICKS_PER_SECOND;
            long horizon = Math.max(MIN_QUERY_HORIZON_TICKS, maxLead + MIN_QUERY_HORIZON_TICKS);
            List<TrainService> services = RailwayNavigatorCompat.getUpcomingServices(
                    auto.boundStation(), now, horizon);
            actions.addAll(AutoBroadcastEngine.evaluate(
                    auto, auto.boundStation(), services, now, speaker.getAutoState()));
        }
        if (simurailAvailable) {
            List<SimurailTrainPresence> trains = SimurailCompat.observeTrains(level, auto.boundStation());
            actions.addAll(SimurailAutoEngine.evaluate(
                    auto, auto.boundStation(), trains, gameTime, speaker.getSimurailAutoState()));
        }
        if (actions.isEmpty()) {
            return;
        }
        speaker.setChanged();
        for (AutoBroadcastEngine.Action action : actions) {
            BroadcastManager.broadcastAuto(level, pos, speaker, action);
        }
    }
}
