package com.gathin.tvhome;

import java.util.LinkedHashSet;
import java.util.Set;

/** Stable Android public type IDs; unknown values are kept rather than guessed. */
final class AvCapabilityFormat {
    private AvCapabilityFormat() {}
    static String hdr(int[] values) {
        Set<String> names = new LinkedHashSet<>();
        if (values != null) for (int type : values) {
            switch (type) {
                case 1: names.add("Dolby Vision"); break;
                case 2: names.add("HDR10"); break;
                case 3: names.add("HLG"); break;
                case 4: names.add("HDR10+"); break;
                default: names.add("#" + type);
            }
        }
        return String.join(", ", names);
    }
    static String output(int type) {
        switch (type) {
            case 2: return "Speaker";
            case 3: return "Wired headset";
            case 4: return "Wired headphones";
            case 7: return "Bluetooth SCO";
            case 8: return "Bluetooth A2DP";
            case 9: return "HDMI";
            case 10: return "HDMI ARC";
            case 11: return "USB device";
            case 12: return "USB accessory";
            case 13: return "S/PDIF";
            case 22: return "USB headset";
            case 29: return "HDMI eARC";
            default: return "#" + type;
        }
    }
    static String safe(String value) {
        if (value == null) return "";
        String clean = value.replaceAll("[\\p{Cntrl}]", " ").trim();
        return clean.substring(0, Math.min(120, clean.length()));
    }
}
