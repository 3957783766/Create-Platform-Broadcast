package com.stationbroadcast.server;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.config.BroadcastSchedule;
import com.stationbroadcast.config.BroadcastServerConfig;
import com.stationbroadcast.text.BroadcastScript;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;

/**
 * Evaluates the eight daily schedule slots of a broadcast server. Pure time
 * helpers are separated from the tick entry point so they can be unit tested.
 */
public final class BroadcastServerScheduler {
    public static final int CHECK_INTERVAL_TICKS = 20;
    public static final int TRIGGER_WINDOW_TICKS = 200;
    public static final long TICKS_PER_DAY = 24000L;
    public static final int MINUTES_PER_DAY = 1440;

    private static final Logger LOGGER = StationBroadcastMod.LOGGER;

    private BroadcastServerScheduler() {
    }

    /**
     * Converts clock minutes after midnight (00:00 = 0) to Minecraft day ticks.
     * Minecraft dayTime 0 is 06:00 and each in-game hour is 1000 ticks.
     */
    public static long clockMinutesToDayTicks(int minutes) {
        int normalized = Math.floorMod(minutes, MINUTES_PER_DAY);
        int minutesSinceSix = Math.floorMod(normalized - 360, MINUTES_PER_DAY);
        long ticks = (minutesSinceSix * 1000L + 59L) / 60L;
        return ticks % TICKS_PER_DAY;
    }

    public static String formatMinutes(int minutes) {
        int normalized = Math.floorMod(minutes, MINUTES_PER_DAY);
        return String.format(Locale.ROOT, "%02d:%02d", normalized / 60, normalized % 60);
    }

    public static long occurrenceIndex(long dayTime, int scheduleMinutes) {
        long target = clockMinutesToDayTicks(scheduleMinutes);
        long delta = Math.floorMod(dayTime - target, TICKS_PER_DAY);
        return Math.floorDiv(dayTime - delta, TICKS_PER_DAY);
    }

    public static boolean isDue(long dayTime, BroadcastSchedule schedule, long lastFiredOccurrence) {
        if (schedule == null || !schedule.enabled()) {
            return false;
        }
        long target = clockMinutesToDayTicks(schedule.minutes());
        long delta = Math.floorMod(dayTime - target, TICKS_PER_DAY);
        if (delta >= TRIGGER_WINDOW_TICKS) {
            return false;
        }
        return occurrenceIndex(dayTime, schedule.minutes()) != lastFiredOccurrence;
    }

    public static void tick(ServerLevel level, BlockPos pos, BroadcastServerBlockEntity server) {
        if (level == null || pos == null || server == null) {
            return;
        }
        long gameTime = level.getGameTime();
        long lastCheck = server.getLastScheduleCheckGameTime();
        if (lastCheck != Long.MIN_VALUE && gameTime >= lastCheck && gameTime - lastCheck < CHECK_INTERVAL_TICKS) {
            return;
        }
        server.setLastScheduleCheckGameTime(gameTime);
        BroadcastServerConfig config = server.getConfig();
        List<BroadcastSchedule> schedules = config.schedules();
        long dayTime = level.getDayTime();
        boolean stateChanged = false;
        for (int i = 0; i < schedules.size() && i < BroadcastSchedule.COUNT; i++) {
            BroadcastSchedule schedule = schedules.get(i);
            if (schedule == null || !schedule.enabled()) {
                continue;
            }
            if (BroadcastScript.parse(schedule.text()).isEmpty()) {
                continue;
            }
            if (!isDue(dayTime, schedule, server.getLastFiredScheduleDay(i))) {
                continue;
            }
            server.setLastFiredScheduleDay(i, occurrenceIndex(dayTime, schedule.minutes()));
            stateChanged = true;
            BroadcastServerManager.BroadcastResult result = BroadcastServerManager.broadcastText(
                    level, pos, server, schedule.text(), schedule.group(), "schedule#" + (i + 1));
            LOGGER.info("Scheduled broadcast #{} fired at {} in {}: time={}, group={}, matched={}, activeSpeakers={}, recipients={}",
                    i + 1, pos.toShortString(), level.dimension().location(),
                    formatMinutes(schedule.minutes()),
                    schedule.group().isEmpty() ? "*" : schedule.group(),
                    result.matched(), result.active(), result.players());
        }
        if (stateChanged) {
            server.setChanged();
        }
    }
}
