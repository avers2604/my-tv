package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.KeyEvent;

import java.util.function.BooleanSupplier;

/** One bounded input switch per boot or wake, shared by Home and its accessibility helper. */
final class HdmiStart {
    private static final long INITIAL_DELAY_MS = 1400;
    private static final long RETRY_DELAY_MS = 1600;
    private static final long WINDOW_MS = 12_000;
    private static final String LAST_RESULT = "last_hdmi_start";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Attempt pending;

    private HdmiStart() {}

    static void afterBoot(Context context, InputPlayback playback, BooleanSupplier allowed) {
        SharedPreferences settings = settings(context);
        if (!configured(settings)) return;
        SharedPreferences boot = context.getSharedPreferences(OpenOnStart.BOOT_PREFS, Context.MODE_PRIVATE);
        int current = OpenOnStart.boot(context);
        if (current < 0) {
            outcome(context, R.string.hdmi_status_no_boot);
            return;
        }
        if (!OpenOnStart.due(current, boot.getInt(OpenOnStart.BOOT_KEY, -1), TricolorInput.START_TARGET,
                context.getPackageName())) return;
        // Remember the boot before starting another activity, which can evict Home on a low-memory TV.
        if (!boot.edit().putInt(OpenOnStart.BOOT_KEY, current).commit()) return;
        schedule(context, playback, allowed, false);
    }

    static void afterWake(Context context, InputPlayback playback, BooleanSupplier allowed) {
        SharedPreferences settings = settings(context);
        if (pending != null || !configured(settings)
                || !settings.getBoolean(OpenOnStart.HDMI_ON_WAKE_KEY, false)) return;
        schedule(context, playback, allowed, true);
    }

    static void userKey(Context context, KeyEvent event) {
        if (pending == null || event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0
                || event.getKeyCode() == KeyEvent.KEYCODE_POWER || event.getKeyCode() == KeyEvent.KEYCODE_WAKEUP
                || event.getKeyCode() == KeyEvent.KEYCODE_SLEEP) return;
        MAIN.removeCallbacks(pending);
        pending = null;
        outcome(context, R.string.hdmi_status_cancelled);
    }

    static int lastStatus(Context context) {
        // Persist a stable status number because Android's generated resource IDs can change between updates.
        switch (settings(context).getInt(LAST_RESULT, 0)) {
            case 1: return R.string.hdmi_status_waiting;
            case 2: return R.string.hdmi_status_sent;
            case 3: return R.string.hdmi_status_unavailable;
            case 4: return R.string.hdmi_status_cancelled;
            case 5: return R.string.hdmi_status_no_boot;
            default: return R.string.hdmi_status_none;
        }
    }

    private static void schedule(Context context, InputPlayback playback, BooleanSupplier allowed, boolean wake) {
        if (pending != null) MAIN.removeCallbacks(pending);
        pending = new Attempt(context.getApplicationContext(), playback, allowed, wake);
        outcome(context, R.string.hdmi_status_waiting);
        MAIN.postDelayed(pending, INITIAL_DELAY_MS);
    }

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    private static boolean configured(SharedPreferences settings) {
        return TricolorInput.START_TARGET.equals(settings.getString(OpenOnStart.KEY, ""))
                && !settings.getString(TricolorInput.KEY, "").isEmpty();
    }

    private static void outcome(Context context, int result) {
        int value = result == R.string.hdmi_status_waiting ? 1 : result == R.string.hdmi_status_sent ? 2
                : result == R.string.hdmi_status_unavailable ? 3 : result == R.string.hdmi_status_cancelled ? 4 : 5;
        settings(context).edit().putInt(LAST_RESULT, value).apply();
    }

    private static final class Attempt implements Runnable {
        final Context app;
        final InputPlayback playback;
        final BooleanSupplier allowed;
        final boolean wake;
        final long deadline = SystemClock.elapsedRealtime() + WINDOW_MS;

        Attempt(Context app, InputPlayback playback, BooleanSupplier allowed, boolean wake) {
            this.app = app;
            this.playback = playback;
            this.allowed = allowed;
            this.wake = wake;
        }

        private boolean open(SharedPreferences settings) {
            try {
                return playback.openTricolor(settings.getString(TricolorInput.KEY, ""),
                        settings.getString(TricolorInput.CEC_KEY, TricolorInput.CEC_AUTO));
            } catch (RuntimeException unavailable) {
                android.util.Log.w("MyTv.HdmiStart", "TV input service is not ready", unavailable);
                return false;
            }
        }

        @Override public void run() {
            if (pending != this) return;
            SharedPreferences settings = settings(app);
            if (!configured(settings) || (wake && !settings.getBoolean(OpenOnStart.HDMI_ON_WAKE_KEY, false))) {
                pending = null;
                outcome(app, R.string.hdmi_status_cancelled);
                return;
            }
            PowerManager power = app.getSystemService(PowerManager.class);
            if (allowed.getAsBoolean() && (power == null || power.isInteractive()) && open(settings)) {
                pending = null;
                outcome(app, R.string.hdmi_status_sent);
                return;
            }
            long remaining = deadline - SystemClock.elapsedRealtime();
            if (remaining > 0) {
                MAIN.postDelayed(this, Math.min(remaining, RETRY_DELAY_MS));
            } else {
                pending = null;
                outcome(app, R.string.hdmi_status_unavailable);
            }
        }
    }
}
