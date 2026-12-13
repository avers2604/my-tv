package com.gathin.tvhome;

import android.annotation.SuppressLint;
import android.view.KeyEvent;

/** A shortcut on Home, limited to spare keys to keep TV and receiver controls available. */
final class TricolorRemote {
    static final String KEY_CODE = "tricolor_remote_key";
    static final String SCAN_CODE = "tricolor_remote_scan";
    static final int UNASSIGNED = -1;

    private TricolorRemote() {
    }

    // App-button keycodes are compile-time integers, including on firmware that backports them.
    @SuppressLint("InlinedApi")
    static boolean canAssign(int key, int scan) {
        return key >= 1000 || (key == KeyEvent.KEYCODE_UNKNOWN && scan > 0)
                || (key >= KeyEvent.KEYCODE_F1 && key <= KeyEvent.KEYCODE_F12)
                || (key >= KeyEvent.KEYCODE_PROG_RED && key <= KeyEvent.KEYCODE_PROG_BLUE)
                || (key >= KeyEvent.KEYCODE_BUTTON_1 && key <= KeyEvent.KEYCODE_BUTTON_16)
                || (key >= KeyEvent.KEYCODE_VIDEO_APP_1 && key <= KeyEvent.KEYCODE_DEMO_APP_4);
    }

    static boolean matches(int savedKey, int savedScan, int key, int scan) {
        return canAssign(savedKey, savedScan) && savedKey == key && (savedScan <= 0 || savedScan == scan);
    }
}
