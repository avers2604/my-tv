package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.util.Calendar;

/** Explicitly selected recommendations; system settings are opened only on a user's action. */
final class AvProfiles {
    private static final String SCENARIO = "av_recommendation_scenario";
    private static final String AUTO = "av_recommendation_night";
    private AvProfiles() {}

    static void show(Activity activity) {
        SharedPreferences prefs = activity.getSharedPreferences(Config.SETTINGS_NAME, Activity.MODE_PRIVATE);
        String[] names = activity.getResources().getStringArray(R.array.av_profile_names);
        String[] descriptions = activity.getResources().getStringArray(R.array.av_profile_descriptions);
        int scenario = AvProfilePolicy.safe(prefs.getInt(SCENARIO, AvProfilePolicy.TV));
        boolean automatic = prefs.getBoolean(AUTO, false);
        int recommended = automatic
                ? AvProfilePolicy.recommend(scenario, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                : scenario;
        CharSequence[] actions = {
                activity.getString(R.string.av_profile_selected, names[scenario]),
                activity.getString(R.string.av_profile_night, activity.getString(automatic ? R.string.on : R.string.off)),
                activity.getString(R.string.av_profile_recommended, names[recommended]),
                activity.getString(R.string.quick_picture),
                activity.getString(R.string.quick_sound)
        };
        new AlertDialog.Builder(activity).setTitle(R.string.av_profiles)
                .setItems(actions, (dialog, item) -> {
                    if (item == 0) {
                        new AlertDialog.Builder(activity).setTitle(R.string.av_profile_scenario)
                                .setSingleChoiceItems(names, scenario, (choice, index) -> {
                                    prefs.edit().putInt(SCENARIO, index).apply();
                                    choice.dismiss();
                                    show(activity);
                                }).setNegativeButton(android.R.string.cancel, (d, w) -> show(activity)).show();
                    } else if (item == 1) {
                        prefs.edit().putBoolean(AUTO, !automatic).apply();
                        show(activity);
                    } else if (item == 2) {
                        new AlertDialog.Builder(activity).setTitle(names[recommended])
                                .setMessage(descriptions[recommended] + "\n\n"
                                        + activity.getString(R.string.av_profile_disclaimer))
                                .setPositiveButton(R.string.quick_picture, (d, w) ->
                                        open(activity, SystemSettings.displayIntent(activity)))
                                .setNeutralButton(R.string.quick_sound, (d, w) ->
                                        open(activity, SystemSettings.soundIntent(activity)))
                                .setNegativeButton(android.R.string.cancel, (d, w) -> show(activity)).show();
                    } else {
                        open(activity, item == 3 ? SystemSettings.displayIntent(activity)
                                : SystemSettings.soundIntent(activity));
                    }
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private static void open(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }
}
