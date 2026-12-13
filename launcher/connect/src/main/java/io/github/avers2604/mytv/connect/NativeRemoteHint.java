package io.github.avers2604.mytv.connect;

import java.util.Locale;

/** Shared Android TV / Google TV service discovery; advertisements are untrusted hints. */
final class NativeRemoteHint {
    static final String TYPE = "_androidtvremote2._tcp.";
    private NativeRemoteHint() {}
    static boolean accepts(String type, String name) {
        if (type == null || name == null || name.trim().isEmpty() || name.length() > 128) return false;
        String t = type.toLowerCase(Locale.ROOT);
        return TYPE.equals(t) || "_androidtvremote2._tcp".equals(t)
                || "_androidtvremote2._tcp.local.".equals(t);
    }
    static String label(String name) {
        return name.replaceAll("[\\p{C}\\p{Zl}\\p{Zp}]", " ");
    }
}
