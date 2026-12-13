package com.gathin.tvhome;

import java.util.Locale;
import java.util.regex.Pattern;

/** Identification only, not a feature or permission decision. */
enum TclPlatform {
    R51MT05, T221T01, UNKNOWN;

    private static final Pattern R51 = Pattern.compile("(?<![A-Z0-9])R51MT05(?![A-Z0-9])");
    private static final Pattern T221 = Pattern.compile("(?<![A-Z0-9])T221T01(?![A-Z0-9])");

    private static boolean isFamilyBrand(String value) {
        return "TCL".equalsIgnoreCase(value) || "iFFALCON".equalsIgnoreCase(value);
    }

    static TclPlatform detect(String manufacturer, String brand, String... publicBuildFields) {
        if (!isFamilyBrand(manufacturer) && !isFamilyBrand(brand)) return UNKNOWN;
        boolean r51 = false, t221 = false;
        if (publicBuildFields != null) for (String value : publicBuildFields) {
            if (value == null) continue;
            String field = value.toUpperCase(Locale.ROOT);
            r51 |= R51.matcher(field).find();
            t221 |= T221.matcher(field).find();
        }
        if (r51 == t221) return UNKNOWN;
        return r51 ? R51MT05 : T221T01;
    }
}
