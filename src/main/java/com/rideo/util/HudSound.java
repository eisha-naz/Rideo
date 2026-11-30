package com.rideo.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/**
 * Tiny synthesized UI sound set (no audio files) for the HUD landing screen.
 * All playback is best-effort: if no audio device exists it silently does nothing.
 */
public final class HudSound {

    private static final float RATE = 22050f;
    private static final AudioFormat FMT = new AudioFormat(RATE, 16, 1, true, false);
    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "hud-sound");
        t.setDaemon(true);
        return t;
    });

    private static final byte[] HOVER = synth(2100, 2600, 0.035, 0.07, 55);
    private static final byte[] CLICK = synth(1100, 520, 0.085, 0.16, 38);
    private static final byte[] OPEN = synth(420, 1300, 0.22, 0.14, 12);

    private static volatile boolean enabled = true;

    private HudSound() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        enabled = on;
    }

    public static void hover() {
        play(HOVER);
    }

    public static void click() {
        play(CLICK);
    }

    public static void open() {
        play(OPEN);
    }

    private static void play(byte[] pcm) {
        if (!enabled) {
            return;
        }
        POOL.execute(() -> {
            try (Clip clip = AudioSystem.getClip()) {
                clip.open(FMT, pcm, 0, pcm.length);
                clip.start();
                Thread.sleep((long) (pcm.length / 2 / RATE * 1000) + 40);
            } catch (Exception ignored) {
                // no audio device / unsupported line: UI keeps working silently
            }
        });
    }

    /** Frequency sweep with a short attack and exponential decay, 16-bit mono PCM. */
    private static byte[] synth(double f0, double f1, double sec, double vol, double decay) {
        int n = (int) (RATE * sec);
        byte[] out = new byte[n * 2];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double f = f0 + (f1 - f0) * (i / (double) n);
            phase += 2 * Math.PI * f / RATE;
            double env = Math.min(1, t / 0.003) * Math.exp(-t * decay);
            double s = (Math.sin(phase) * 0.8 + Math.sin(phase * 2) * 0.2) * env * vol;
            short v = (short) (s * Short.MAX_VALUE);
            out[2 * i] = (byte) (v & 0xFF);
            out[2 * i + 1] = (byte) ((v >> 8) & 0xFF);
        }
        return out;
    }
}
