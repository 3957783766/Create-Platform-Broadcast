package com.stationbroadcast.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import java.io.ByteArrayInputStream;

/**
 * Immutable PCM sound cue used by {@link JinglePlayer}. The built-in cues are
 * synthesized in Java so no external audio files are required.
 */
public final class SoundCue {
    public static final int SAMPLE_RATE = 44100;

    private static final SoundCue DING_DONG = createDingDong();
    private static final SoundCue DU = createDu();

    private final String name;
    private final byte[] pcm;
    private final int sampleRate;

    public SoundCue(String name, byte[] pcm, int sampleRate) {
        this.name = name == null ? "" : name;
        this.pcm = pcm == null ? new byte[0] : pcm.clone();
        this.sampleRate = sampleRate > 0 ? sampleRate : SAMPLE_RATE;
    }

    public static SoundCue dingDong() {
        return DING_DONG;
    }

    public static SoundCue du() {
        return DU;
    }

    public String name() {
        return name;
    }

    public int sampleRate() {
        return sampleRate;
    }

    public int pcmBytes() {
        return pcm.length;
    }

    public int durationMillis() {
        long frames = pcm.length / 2L;
        return (int) Math.round(frames * 1000.0 / sampleRate);
    }

    public AudioInputStream openStream() {
        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        return new AudioInputStream(new ByteArrayInputStream(pcm), format, pcm.length / 2L);
    }

    private static SoundCue createDingDong() {
        int dingSamples = SAMPLE_RATE * 320 / 1000;
        int gapSamples = SAMPLE_RATE * 40 / 1000;
        int dongSamples = SAMPLE_RATE * 480 / 1000;
        byte[] pcm = new byte[(dingSamples + gapSamples + dongSamples) * 2];
        int offset = writeTone(pcm, 0, 880.0, dingSamples, 0.60, 0.008, 0.030, 0.13);
        offset += gapSamples * 2;
        writeTone(pcm, offset, 660.0, dongSamples, 0.60, 0.008, 0.050, 0.20);
        return new SoundCue("ding-dong", pcm, SAMPLE_RATE);
    }

    private static SoundCue createDu() {
        int samples = SAMPLE_RATE * 300 / 1000;
        byte[] pcm = new byte[samples * 2];
        writeTone(pcm, 0, 520.0, samples, 0.60, 0.005, 0.035, 0.12);
        return new SoundCue("du", pcm, SAMPLE_RATE);
    }

    private static int writeTone(byte[] pcm, int byteOffset, double frequency, int samples,
                                 double amplitude, double attackSeconds, double releaseSeconds, double decaySeconds) {
        int attack = Math.max(1, (int) (attackSeconds * SAMPLE_RATE));
        int release = Math.max(1, (int) (releaseSeconds * SAMPLE_RATE));
        double decay = Math.max(0.01, decaySeconds);
        int offset = byteOffset;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) SAMPLE_RATE;
            double envelope = Math.exp(-t / decay);
            if (i < attack) {
                envelope *= i / (double) attack;
            }
            int remaining = samples - 1 - i;
            if (remaining < release) {
                envelope *= remaining / (double) release;
            }
            double phase = 2.0 * Math.PI * frequency * t;
            double wave = Math.sin(phase) + 0.28 * Math.sin(2.0 * phase) + 0.10 * Math.sin(3.0 * phase);
            double value = Math.tanh(wave) * amplitude * envelope;
            value = Math.max(-1.0, Math.min(1.0, value));
            int sample = (int) Math.round(value * 32767.0);
            pcm[offset++] = (byte) (sample & 0xFF);
            pcm[offset++] = (byte) ((sample >> 8) & 0xFF);
        }
        return offset;
    }
}
