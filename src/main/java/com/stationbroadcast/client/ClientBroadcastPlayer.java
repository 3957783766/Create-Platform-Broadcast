package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.audio.JinglePlayer;
import com.stationbroadcast.audio.TtsSpeaker;
import com.stationbroadcast.network.BroadcastS2CPayload;
import com.stationbroadcast.text.BroadcastScript;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Receives broadcast payloads on the client, plays jingles and invokes the
 * local Windows TTS. Falls back to chat + log when TTS is unavailable or fails.
 */
public final class ClientBroadcastPlayer {
    private static final Logger LOGGER = StationBroadcastMod.LOGGER;
    private static final ExecutorService AUDIO_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "StationBroadcast-Audio");
        thread.setDaemon(true);
        return thread;
    });

    private ClientBroadcastPlayer() {
    }

    public static void handle(BroadcastS2CPayload payload) {
        if (payload == null) {
            return;
        }
        BroadcastScript script = BroadcastScript.parse(payload.text());
        if (script.isEmpty()) {
            LOGGER.warn("Received a broadcast payload without speakable text; ignoring");
            return;
        }
        if (!TtsSpeaker.isWindows()) {
            LOGGER.warn("Local Windows TTS is unavailable on this operating system; showing broadcast in chat instead");
            showChatFallback(script);
            return;
        }
        AUDIO_EXECUTOR.execute(() -> playBroadcast(script, payload.volume(), payload.speed(),
                payload.playStart(), payload.playEnd()));
    }

    private static void playBroadcast(BroadcastScript script, int volume, double speed,
                                      boolean playStart, boolean playEnd) {
        try {
            if (playStart) {
                int jingleMs = JinglePlayer.playStart(volume);
                // Play the whole start jingle, then wait about one second before speaking.
                sleepQuietly((jingleMs > 0 ? jingleMs : 0L) + 1000L);
            }

            TtsSpeaker.Result result = TtsSpeaker.speak(script, volume, speed);
            if (!result.success()) {
                LOGGER.warn("Windows TTS failed ({}); falling back to chat display", result.detail());
                showChatFallback(script);
                return;
            }
            LOGGER.info("Broadcast spoken on client via Windows TTS ({})", result.detail());

            if (playEnd) {
                int endMs = JinglePlayer.playEnd(volume);
                sleepQuietly(Math.min((endMs > 0 ? endMs : 0L) + 150L, 10_000L));
            }
        } catch (Throwable t) {
            LOGGER.error("Unexpected error while playing broadcast; falling back to chat display", t);
            showChatFallback(script);
        }
    }

    private static void showChatFallback(BroadcastScript script) {
        String plain = script.plainText();
        if (plain.isBlank()) {
            return;
        }
        try {
            Minecraft.getInstance().execute(() -> {
                try {
                    LocalPlayer player = Minecraft.getInstance().player;
                    if (player != null) {
                        Component message = Component.translatable("message.stationbroadcast.chat_prefix")
                                .withStyle(ChatFormatting.GOLD)
                                .append(Component.literal(plain).withStyle(ChatFormatting.YELLOW));
                        player.displayClientMessage(message, false);
                    }
                } catch (Throwable t) {
                    LOGGER.warn("Failed to display broadcast in chat: {}", t.toString());
                }
            });
        } catch (Throwable t) {
            LOGGER.warn("Failed to schedule chat fallback: {}", t.toString());
        }
    }

    private static void sleepQuietly(long millis) {
        if (millis <= 0L) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
