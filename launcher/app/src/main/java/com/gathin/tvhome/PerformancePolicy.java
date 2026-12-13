package com.gathin.tvhome;

/** Pure decisions; no Android runtime required for unit tests. */
final class PerformancePolicy {
    static final String AUTO = "auto", LITE = "lite", NORMAL = "normal";
    static final long LOW_RAM_BYTES = 1536L * 1024 * 1024;
    private PerformancePolicy() {}

    static boolean lite(String mode, boolean lowRam, long totalBytes) {
        if (LITE.equals(mode)) return true;
        if (NORMAL.equals(mode)) return false;
        return lowRam || (totalBytes > 0 && totalBytes <= LOW_RAM_BYTES);
    }

    static int[] wallpaperTarget(int width, int height, boolean lite) {
        width = Math.max(1, width);
        height = Math.max(1, height);
        if (!lite) return new int[]{width, height};
        double ratio = Math.min(1.0, Math.min(1280.0 / width, 720.0 / height));
        return new int[]{Math.max(1, (int) Math.round(width * ratio)),
                Math.max(1, (int) Math.round(height * ratio))};
    }
}
