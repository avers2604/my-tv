package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;

/** The standard Input key and a per-TV alternative learned in Launcher settings. */
final class SourceRemote {
    static final String KEY = "source_remote_key";
    static final String SCAN = "source_remote_scan";

    private SourceRemote() {}

    static boolean canAssign(int key, int scan) {
        return TclRemote.target(key, scan) == null && (key == KeyEvent.KEYCODE_TV_INPUT
                || key == KeyEvent.KEYCODE_TV || TricolorRemote.canAssign(key, scan));
    }

    static boolean matches(int savedKey, int savedScan, int key, int scan) {
        return canAssign(savedKey, savedScan) && savedKey == key && (savedScan <= 0 || savedScan == scan);
    }

    static boolean handle(Context context, KeyEvent event, boolean acceptStandard) {
        if (TclRemote.isDiagnosing()) return false;
        int key = event.getKeyCode();
        int scan = event.getScanCode();
        if (!canAssign(key, scan)) return false;
        if (!(acceptStandard && key == KeyEvent.KEYCODE_TV_INPUT)) {
            SharedPreferences settings = context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
            if (!matches(settings.getInt(KEY, TricolorRemote.UNASSIGNED), settings.getInt(SCAN, 0), key, scan))
                return false;
        }
        return RemoteKeys.handle(context, event, RemoteKeys.INPUTS, null);
    }
}
