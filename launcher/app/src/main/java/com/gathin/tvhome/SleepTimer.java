package com.gathin.tvhome;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.Toast;

public final class SleepTimer extends BroadcastReceiver {
    private static final String DEADLINE = "sleep_deadline";
    private static final String BOOT = "sleep_boot";
    static final int[] DURATIONS = {0, 15, 30, 60, 90};

    static boolean available() {
        return Build.VERSION.SDK_INT >= 28 && HomeKeyService.running != null;
    }

    static int minutesLeft(Context context) {
        SharedPreferences preferences = context.getSharedPreferences("sleep_timer", Context.MODE_PRIVATE);
        long remaining = preferences.getLong(DEADLINE, 0) - SystemClock.elapsedRealtime();
        if (remaining <= 0 || preferences.getInt(BOOT, -1) != OpenOnStart.boot(context)) return 0;
        return (int) Math.min(90, (remaining + 59_999) / 60_000);
    }

    static void set(Context context, int minutes) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) return;
        PendingIntent callback = PendingIntent.getBroadcast(context, 0, new Intent(context, SleepTimer.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        alarms.cancel(callback);
        SharedPreferences.Editor change = context.getSharedPreferences("sleep_timer", Context.MODE_PRIVATE).edit();
        if (minutes > 0) {
            long deadline = SystemClock.elapsedRealtime() + minutes * 60_000L;
            change.putLong(DEADLINE, deadline).putInt(BOOT, OpenOnStart.boot(context)).apply();
            alarms.set(AlarmManager.ELAPSED_REALTIME, deadline, callback);
        } else change.clear().apply();
    }

    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences preferences = context.getSharedPreferences("sleep_timer", Context.MODE_PRIVATE);
        long deadline = preferences.getLong(DEADLINE, 0);
        if (deadline == 0 || deadline > SystemClock.elapsedRealtime()
                || preferences.getInt(BOOT, -1) != OpenOnStart.boot(context)) return;
        preferences.edit().clear().apply();
        PowerManager power = context.getSystemService(PowerManager.class);
        if (power == null || !power.isInteractive()) return;
        if (!available() || !HomeKeyService.running.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)) {
            Toast.makeText(context, R.string.sleep_unavailable, Toast.LENGTH_LONG).show();
        }
    }
}
