package com.gathin.tvhome;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;

import java.lang.ref.WeakReference;

/** The three buttons reported by the TCL Smart TV Pro remote. Both codes must match. */
final class TclRemote {
    static final String QUICK_SETTINGS = "quick_settings";
    static final String V2RAY_TUN = "v2raytun";
    static final String RUTUBE = "rutube_tv";
    static final String RUTUBE_TV_PACKAGE = "ru.rutube.app.tv";
    static final String RUTUBE_PACKAGE = "ru.rutube.app";
    private static WeakReference<Dialog> capture = new WeakReference<>(null);

    private TclRemote() {}

    static String target(int key, int scan) {
        if (key == 4077 && scan == 233) return QUICK_SETTINGS;
        if (key == 4140 && scan == 748) return V2RAY_TUN;
        if (key == 4057 && scan == 236) return RUTUBE;
        return null;
    }

    static void captureKeys(Dialog dialog) {
        capture = new WeakReference<>(dialog);
    }

    static boolean isDiagnosing() {
        Dialog dialog = capture.get();
        return dialog != null && dialog.isShowing() && dialog.getWindow() != null
                && dialog.getWindow().getDecorView().isAttachedToWindow();
    }

    static boolean handle(Context context, KeyEvent event) {
        if (isDiagnosing()) return false;
        int key = event.getKeyCode();
        int scan = event.getScanCode();
        String action = target(key, scan);
        if (action == null) return false;
        SharedPreferences settings = context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
        if (!settings.getString(TricolorInput.KEY, "").isEmpty()
                && TricolorRemote.matches(settings.getInt(TricolorRemote.KEY_CODE, TricolorRemote.UNASSIGNED),
                settings.getInt(TricolorRemote.SCAN_CODE, 0), key, scan)) return false;
        return RemoteKeys.handle(context, event, action, null);
    }
}
