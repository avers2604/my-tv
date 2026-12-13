package com.gathin.tvhome;

import java.util.regex.Pattern;

/** Only an installed application's normal launch entry; never a component, intent or URI. */
final class RemoteAppTarget {
    private static final String PREFIX = "app:";
    private static final Pattern PACKAGE = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    private RemoteAppTarget() {}

    static boolean reserved(String value) { return value != null && value.startsWith(PREFIX); }

    static String packageName(String value) {
        if (!reserved(value)) return null;
        String pkg = value.substring(PREFIX.length());
        return pkg.length() <= 255 && PACKAGE.matcher(pkg).matches() ? pkg : null;
    }

    static String of(String pkg) {
        String value = PREFIX + pkg;
        return packageName(value) == null ? null : value;
    }
}
