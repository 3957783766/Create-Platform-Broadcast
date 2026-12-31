package com.stationbroadcast.audio;

import com.stationbroadcast.config.SpeakerConfig;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Plays the start (ding-dong) and end (du) jingles. Custom WAV files in
 * {@code config/stationbroadcast/start.wav} and {@code end.wav} are preferred;
 * if they are missing or unusable the built-in synthesized cues are played.
 */
public final class JinglePlayer {
    public static final String CONFIG_FOLDER = "stationbroadcast";
    private static final Logger LOGGER = LoggerFactory.getLogger("stationbroadcast");
    private static final ScheduledExecutorService CLOSER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "StationBroadcast-JingleCloser");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile boolean folderHintLogged;

    private JinglePlayer() {
    }

    public static int playStart(int volume) {
        return play("start", SoundCue.dingDong(), volume);
    }

    public static int playEnd(int volume) {
        return play("end", SoundCue.du(), volume);
    }

    private static int play(String cueName, SoundCue fallback, int volume) {
        int clampedVolume = SpeakerConfig.clampVolume(volume);
        if (clampedVolume <= 0) {
            return 0;
        }
        Clip clip = null;
        try {
            Path directory = resolveJingleDirectory();
            Path customFile = directory.resolve(cueName + ".wav");
            logFolderHint(directory);

            boolean useCustom = false;
            try {
                useCustom = Files.isRegularFile(customFile) && Files.size(customFile) > 44L;
            } catch (Exception ignored) {
                useCustom = false;
            }

            int durationMs = 0;
            if (useCustom) {
                try {
                    clip = openClip(customFile.toFile());
                    durationMs = (int) (clip.getMicrosecondLength() / 1000L);
                    LOGGER.debug("Playing custom {} jingle: {} ({} ms)", cueName, customFile.toAbsolutePath(), durationMs);
                } catch (Exception e) {
                    LOGGER.warn("Failed to load custom jingle {} ({}); using built-in tone instead",
                            customFile.toAbsolutePath(), e.toString());
                    closeQuietly(clip);
                    clip = null;
                }
            }
            if (clip == null) {
                AudioInputStream stream = fallback.openStream();
                try {
                    clip = openClip(stream);
                } finally {
                    stream.close();
                }
                durationMs = fallback.durationMillis();
                LOGGER.debug("Playing built-in synthesized {} jingle ({} ms)", cueName, durationMs);
            }

            applyVolume(clip, clampedVolume);
            clip.start();
            final Clip playing = clip;
            long closeDelay = Math.max(600L, durationMs + 800L);
            CLOSER.schedule(() -> closeQuietly(playing), closeDelay, TimeUnit.MILLISECONDS);
            return Math.max(0, durationMs);
        } catch (Exception | LinkageError e) {
            closeQuietly(clip);
            LOGGER.warn("Unable to play {} jingle: {}", cueName, e.toString());
            return 0;
        }
    }

    private static Path resolveJingleDirectory() {
        try {
            Path configDir = FabricLoader.getInstance().getConfigDir();
            if (configDir != null) {
                return configDir.resolve(CONFIG_FOLDER);
            }
        } catch (Throwable ignored) {
            // Outside a Fabric runtime (e.g. unit tests) the loader is unavailable.
        }
        return Path.of(System.getProperty("user.dir", ".")).resolve("config").resolve(CONFIG_FOLDER);
    }

    private static void logFolderHint(Path directory) {
        if (folderHintLogged) {
            return;
        }
        folderHintLogged = true;
        try {
            Files.createDirectories(directory);
        } catch (Exception e) {
            LOGGER.debug("Could not create jingle directory {}: {}", directory, e.toString());
        }
        LOGGER.info("Station Broadcast jingles: optional custom WAV directory is {} (missing start.wav/end.wav use built-in tones)",
                directory.toAbsolutePath());
    }

    private static Clip openClip(File file) throws Exception {
        AudioInputStream stream = AudioSystem.getAudioInputStream(file);
        try {
            return openClip(stream);
        } finally {
            stream.close();
        }
    }

    private static Clip openClip(AudioInputStream stream) throws Exception {
        Clip clip = AudioSystem.getClip();
        try {
            clip.open(stream);
            return clip;
        } catch (Exception e) {
            closeQuietly(clip);
            throw e;
        }
    }

    private static void applyVolume(Clip clip, int volume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = (float) (20.0 * Math.log10(Math.max(0.001, volume / 100.0)));
        db = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
        try {
            gain.setValue(db);
        } catch (Exception e) {
            LOGGER.debug("Could not apply jingle volume: {}", e.toString());
        }
    }

    private static void closeQuietly(Clip clip) {
        if (clip == null) {
            return;
        }
        try {
            if (clip.isOpen()) {
                clip.close();
            }
        } catch (Exception ignored) {
            // Nothing useful can be done while closing a sound clip.
        }
    }
}
