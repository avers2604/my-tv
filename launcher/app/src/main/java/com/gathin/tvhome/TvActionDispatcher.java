package com.gathin.tvhome;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.widget.Toast;

/** Shared implementation for explicit local user actions. No remote/network entry point. */
final class TvActionDispatcher {
    enum Result { SENT, FIXED_VOLUME, UNAVAILABLE }
    private TvActionDispatcher() {}

    static Result execute(Context context, TvAction action) {
        if (context == null || action == null) return Result.UNAVAILABLE;
        try {
            switch (action) {
                case VOLUME_DOWN: case VOLUME_UP: case MUTE:
                    AudioManager audio = context.getSystemService(AudioManager.class);
                    if (audio == null) return Result.UNAVAILABLE;
                    if (audio.isVolumeFixed()) return Result.FIXED_VOLUME;
                    int direction = action == TvAction.VOLUME_DOWN ? AudioManager.ADJUST_LOWER
                            : action == TvAction.VOLUME_UP ? AudioManager.ADJUST_RAISE
                            : AudioManager.ADJUST_TOGGLE_MUTE;
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
                    return Result.SENT;
                case PICTURE: return start(context, SystemSettings.displayIntent(context));
                case SOUND: return start(context, SystemSettings.soundIntent(context));
                case QUICK_CONTROL: return start(context, new Intent(context, QuickSettingsActivity.class));
                case TRICOLOR:
                    SharedPreferences prefs = context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
                    String port = prefs.getString(TricolorInput.KEY, "");
                    if (port == null || port.isEmpty()) return Result.UNAVAILABLE;
                    String cec = prefs.getString(TricolorInput.CEC_KEY, TricolorInput.CEC_AUTO);
                    return new InputPlayback(context, Config.load(context)).openTricolor(port, cec)
                            ? Result.SENT : Result.UNAVAILABLE;
                default: return Result.UNAVAILABLE;
            }
        } catch (RuntimeException unavailable) {
            return Result.UNAVAILABLE;
        }
    }

    private static Result start(Context context, Intent intent) {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return Result.SENT;
    }

    static void feedback(Context context, Result result, boolean volume) {
        if (result == Result.SENT && !volume) return;
        int message = result == Result.FIXED_VOLUME ? R.string.av_output_fixed
                : result == Result.SENT ? R.string.av_output_sent : R.string.not_available;
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
