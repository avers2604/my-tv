package com.gathin.tvhome;

/** Recommendations only: no writes to the TV hardware or attempts to identify the active app. */
final class AvProfilePolicy {
    static final int TV = 0, CINEMA = 1, SPORT = 2, NIGHT = 3, MUSIC = 4, GAME = 5, ECO = 6;
    static final int COUNT = 7;
    private AvProfilePolicy() {}
    static int safe(int profile) {
        return profile >= 0 && profile < COUNT ? profile : TV;
    }
    static int recommend(int scenario, int hour) {
        int selected = safe(scenario);
        if (selected == MUSIC || selected == GAME || selected == ECO || selected == NIGHT) return selected;
        return hour >= 21 || hour < 7 ? NIGHT : selected;
    }
}
