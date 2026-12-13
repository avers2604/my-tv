package com.gathin.tvhome;

/** Stable preference IDs; unsupported layouts retain the existing home. */
final class HomeDesign {
    static final String KEY = "home_design";
    static final String CLASSIC = "classic";
    static final String AMBIENT = "pure_ambient";
    static final String TRICOLOR_SHORTCUT = "ambient_tricolor_shortcut";
    static final boolean DEFAULT_TRICOLOR_SHORTCUT = false;

    static boolean showTricolorShortcut(boolean enabled, String inputId) {
        return enabled && inputId != null && !inputId.isEmpty();
    }
    private HomeDesign() {}

    static boolean valid(String value) {
        return CLASSIC.equals(value) || AMBIENT.equals(value);
    }

    static boolean useAmbient(String value, boolean rtlHeader) {
        return !rtlHeader && AMBIENT.equals(value);
    }
}
