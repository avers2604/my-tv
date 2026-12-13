package com.gathin.tvhome;

import android.view.KeyEvent;

/** Device-local explicit spare-key binding, with only typed or predefined targets. */
final class RemoteBinding {
    final int key, scan;
    final String tap, hold, physical, twice;
    RemoteBinding(int key, int scan, String tap, String hold) {
        this(key, scan, tap, hold, "");
    }

    RemoteBinding(int key, int scan, String tap, String hold, String physical) {
        this(key, scan, tap, hold, physical, null);
    }

    RemoteBinding(int key, int scan, String tap, String hold, String physical, String twice) {
        this.key = key; this.scan = scan; this.tap = tap; this.hold = hold; this.physical = physical;
        this.twice = twice;
    }

    static boolean eligible(int key) {
        return (key >= KeyEvent.KEYCODE_PROG_RED && key <= KeyEvent.KEYCODE_PROG_BLUE)
                || (key >= KeyEvent.KEYCODE_F1 && key <= KeyEvent.KEYCODE_F12);
    }

    static final String[] PHYSICAL = {"IVI", "TCL Channel", "Okko", "Кинопоиск", "Guard", "Media"};

    static boolean named(String name) {
        for (String label : PHYSICAL) if (label.equals(name)) return true;
        return false;
    }

    // Unknown vendor codes require an explicit physical app-key label and a real scan code.
    @android.annotation.SuppressLint("InlinedApi")
    static boolean eligible(int key, int scan, String physical) {
        if (eligible(key)) return true;
        if (!named(physical)) return false;
        if (key >= KeyEvent.KEYCODE_VIDEO_APP_1 && key <= KeyEvent.KEYCODE_DEMO_APP_4) return true;
        return key >= 1000 && scan > 0;
    }

    static boolean candidate(int key) {
        return eligible(key) || key >= 1000
                || (key >= KeyEvent.KEYCODE_VIDEO_APP_1 && key <= KeyEvent.KEYCODE_DEMO_APP_4);
    }

    static boolean allowed(String target) {
        return RemoteAppTarget.packageName(target) != null || TvAction.parse(target) != null || "screensaver".equals(target)
                || "rutube_tv".equals(target) || "v2raytun".equals(target) || "inputs".equals(target);
    }

    boolean matches(int keyCode, int scanCode) { return key == keyCode && scan == scanCode; }

    String encode() {
        return key + "|" + scan + "|" + tap + "|" + (hold == null ? "" : hold) + "|" + physical
                + "|" + (twice == null ? "" : twice);
    }

    static RemoteBinding decode(String raw) {
        if (raw == null || raw.length() > 1024) return null;
        String[] parts = raw.split("\\|", -1);
        if (parts.length < 4 || parts.length > 6) return null;
        String physical = parts.length >= 5 ? parts[4] : "";
        String twice = parts.length == 6 && !parts[5].isEmpty() ? parts[5] : null;
        if (twice != null && !allowed(twice)) return null;
        if (!physical.isEmpty() && !named(physical)) return null;
        try {
            int key = Integer.parseInt(parts[0]), scan = Integer.parseInt(parts[1]);
            if (!eligible(key, scan, physical) || scan < 0 || !allowed(parts[2])
                    || (!parts[3].isEmpty() && !allowed(parts[3]))) return null;
            return new RemoteBinding(key, scan, parts[2], parts[3].isEmpty() ? null : parts[3], physical, twice);
        } catch (NumberFormatException e) { return null; }
    }
}
