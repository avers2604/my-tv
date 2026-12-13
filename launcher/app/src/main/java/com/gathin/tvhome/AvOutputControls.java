package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.widget.Toast;

/** Explicit user actions only. No stream capture, format changes or direct CEC access. */
final class AvOutputControls {
    private AvOutputControls() {}

    static void show(Activity activity) {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        if (audio == null) {
            Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
            return;
        }
        final boolean fixed;
        try {
            fixed = audio.isVolumeFixed();
        } catch (RuntimeException e) {
            Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
            return;
        }

        // Keep relative commands in the menu; no absolute soundbar level is claimed.
        String[] rows = {
                activity.getString(R.string.av_output_down),
                activity.getString(R.string.av_output_up),
                activity.getString(R.string.av_output_mute),
                activity.getString(R.string.av_output_report),
                activity.getString(R.string.quick_sound)
        };
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.av_output_controls)
                .setItems(rows, (d, which) -> { })
                .setNegativeButton(android.R.string.cancel, null).create();
        dialog.show();
        dialog.getListView().setOnItemClickListener((parent, view, position, id) -> {
            if (position < 3) {
                if (fixed) {
                    Toast.makeText(activity, R.string.av_output_fixed, Toast.LENGTH_LONG).show();
                    return;
                }
                int direction = position == 0 ? AudioManager.ADJUST_LOWER
                        : position == 1 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_TOGGLE_MUTE;
                try {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
                    Toast.makeText(activity, R.string.av_output_sent, Toast.LENGTH_SHORT).show();
                } catch (RuntimeException e) {
                    Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
                }
            } else if (position == 3) {
                dialog.dismiss();
                report(activity, audio);
            } else {
                dialog.dismiss();
                try {
                    activity.startActivity(SystemSettings.soundIntent(activity)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private static void report(Activity activity, AudioManager audio) {
        StringBuilder text = new StringBuilder(activity.getString(R.string.av_output_note)).append("\n\n");
        try {
            AudioDeviceInfo[] devices = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
            if (devices == null) devices = new AudioDeviceInfo[0];
            int[] types = new int[devices.length];
            for (int i = 0; i < devices.length; i++) {
                AudioDeviceInfo d = devices[i];
                types[i] = d.getType();
                String encodings = AvOutputPolicy.encodings(d.getEncodings());
                text.append(AvCapabilityFormat.output(types[i])).append("\n")
                        .append(activity.getString(R.string.av_output_formats)).append(": ")
                        .append(encodings.isEmpty() ? "—" : encodings).append("\n\n");
            }
            text.append(activity.getString(AvOutputPolicy.arcReported(types)
                    ? R.string.av_output_arc_reported : R.string.av_output_arc_unknown));
            if (audio.isVolumeFixed()) text.append("\n\n")
                    .append(activity.getString(R.string.av_output_fixed));
        } catch (RuntimeException e) {
            text.append(activity.getString(R.string.av_cap_unknown));
        }
        new AlertDialog.Builder(activity).setTitle(R.string.av_output_report)
                .setMessage(text.toString()).setPositiveButton(android.R.string.ok, null).show();
    }
}
