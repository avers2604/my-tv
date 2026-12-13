package com.gathin.tvhome;

import android.view.KeyEvent;

/** Device-local explicit spare-key binding, with only typed or predefined targets. */
final class RemoteBinding {
    final int key, scan;
    final String tap, hold;
    RemoteBinding(int key, int scan, String tap, String hold) {
        this.key = key; this.scan = scan; this.tap = tap; this.hold = hold;
    }

    static boolean eligible(int key) {
        return (key >= KeyEvent.KEYCODE_PROG_RED && key <= KeyEvent.KEYCODE_PROG_BLUE)
                || (key >= KeyEvent.KEYCODE_F1 && key <= KeyEvent.KEYCODE_F12);
    }

    static boolean allowed(String target) {
        return TvAction.parse(target) != null || "screensaver".equals(target)
                || "rutube_tv".equals(target) || "v2raytun".equals(target) || "inputs".equals(target);
    }

    boolean matches(int keyCode, int scanCode) { return key == keyCode && scan == scanCode; }

    String encode() { return key + "|" + scan + "|" + tap + "|" + (hold == null ? "" : hold); }

    static RemoteBinding decode(String raw) {
        if (raw == null || raw.length() > 200) return null;
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 4) return null;
        try {
            int key = Integer.parseInt(parts[0]), scan = Integer.parseInt(parts[1]);
            if (!eligible(key) || scan < 0 || !allowed(parts[2])
                    || (!parts[3].isEmpty() && !allowed(parts[3]))) return null;
            return new RemoteBinding(key, scan, parts[2], parts[3].isEmpty() ? null : parts[3]);
        } catch (NumberFormatException e) { return null; }
    }
}
