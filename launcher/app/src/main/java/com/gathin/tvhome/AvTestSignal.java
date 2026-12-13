package com.gathin.tvhome;

/** SDR app-rendered patterns, not a reference HDMI signal. PCM is finite and conservatively scaled. */
final class AvTestSignal {
    static final int GRAY = 0, BLACK_LEVEL = 1, WHITE_LEVEL = 2, COLORS = 3, OVERSCAN = 4;
    static final int RED = 5, GREEN = 6, BLUE = 7, BLACK = 8, WHITE = 9;
    static final int LEFT = 10, RIGHT = 11, COUNT = 12;
    static final int RATE = 48000, FRAMES = RATE * 3 / 5;
    private AvTestSignal() {}

    static int next(int current, int delta) {
        return Math.max(0, Math.min(COUNT - 1, current + delta));
    }
    static boolean isAudio(int pattern) { return pattern == LEFT || pattern == RIGHT; }
    static int[] grayscale(int steps) {
        if (steps < 2) throw new IllegalArgumentException("Need at least two steps");
        int[] values = new int[steps];
        for (int i = 0; i < steps; i++) values[i] = Math.round(i * 255f / (steps - 1));
        return values;
    }
    static short[] tone(boolean right) {
        short[] pcm = new short[FRAMES * 2];
        int fade = RATE / 50;
        for (int i = 0; i < FRAMES; i++) {
            double envelope = Math.min(1.0, Math.min(i, FRAMES - 1 - i) / (double) fade);
            double wave = Math.sin(2 * Math.PI * 440.0 * i / RATE);
            pcm[i * 2 + (right ? 1 : 0)] = (short) Math.round(32767 * .08 * envelope * wave);
        }
        return pcm;
    }
}
