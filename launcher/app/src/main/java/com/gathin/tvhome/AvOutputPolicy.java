package com.gathin.tvhome;

import java.util.LinkedHashSet;
import java.util.Set;

final class AvOutputPolicy {
    private AvOutputPolicy() {}

    static boolean arcReported(int[] types) {
        if (types != null) for (int type : types)
            if (type == 10 || type == 29) return true;
        return false;
    }

    static String encodings(int[] values) {
        Set<String> names = new LinkedHashSet<>();
        if (values != null) for (int value : values) {
            switch (value) {
                case 2: names.add("PCM 16-bit"); break;
                case 3: names.add("PCM 8-bit"); break;
                case 4: names.add("PCM float"); break;
                case 5: names.add("Dolby Digital (AC-3)"); break;
                case 6: names.add("Dolby Digital Plus (E-AC-3)"); break;
                case 7: names.add("DTS"); break;
                case 8: names.add("DTS-HD"); break;
                case 14: names.add("Dolby TrueHD"); break;
                case 18: names.add("Dolby Digital Plus JOC"); break;
                default: names.add("#" + value);
            }
        }
        return String.join(", ", names);
    }
}
