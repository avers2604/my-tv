package com.gathin.tvhome;

import android.content.SharedPreferences;

final class TvProfile {
    static final String KEY = "tv_profile";
    static final String[] IDS = {"family", "cinema", "tricolor", "bedroom"};
    static final int[] LABELS = {R.string.profile_family, R.string.profile_cinema,
            R.string.tricolor, R.string.profile_bedroom};

    private TvProfile() {}

    static int index(SharedPreferences preferences) {
        String current = preferences.getString(KEY, "");
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(current)) return i;
        }
        return -1;
    }

    static void apply(SharedPreferences preferences, int index, boolean hdmiAllowed) {
        SharedPreferences.Editor change = preferences.edit().putString(KEY, IDS[index]);
        change.putInt("columns", index == 0 ? 6 : index == 3 ? 5 : 4)
                .putInt(Config.ROWS_BELOW_DOCK_KEY, 0)
                .putBoolean("animations", index != 3);
        String port = preferences.getString(TricolorInput.KEY, "");
        if (index == 2 && hdmiAllowed && !port.isEmpty()) {
            change.putString(OpenOnStart.KEY, TricolorInput.START_TARGET)
                    .putBoolean(OpenOnStart.HDMI_ON_WAKE_KEY, false);
        } else if (TricolorInput.START_TARGET.equals(preferences.getString(OpenOnStart.KEY, ""))) {
            change.remove(OpenOnStart.KEY).remove(OpenOnStart.HDMI_ON_WAKE_KEY);
        }
        change.apply();
    }
}
