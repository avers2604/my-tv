package com.gathin.tvhome;

import android.app.ActivityManager;
import android.content.Context;

final class PerformanceMode {
    static final String KEY = "performance_mode";
    private PerformanceMode() {}

    static String selection(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getString(KEY, PerformancePolicy.AUTO);
    }

    static boolean isLite(Context context) {
        String mode = selection(context);
        if (PerformancePolicy.LITE.equals(mode)) return true;
        if (PerformancePolicy.NORMAL.equals(mode)) return false;
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) return false;
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(memory);
        return PerformancePolicy.lite(mode, manager.isLowRamDevice(), memory.totalMem);
    }
}
