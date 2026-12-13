package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

/** Portable screen preferences. HDMI input IDs, power behavior and remote keys belong to a specific TV. */
final class TvBackup {
    private static final String[] NUMBERS = {"columns", Config.ROWS_BELOW_DOCK_KEY, Config.DOCK_OPACITY_KEY};
    private static final int[] MINIMUM = {4, 0, 30};
    private static final int[] MAXIMUM = {7, 3, 100};
    private static final String[] FLAGS = {"animations", "advanced_effects", Watching.SHOW_SHARED, Watching.SHOW_PREVIEWS, HomeDesign.TRICOLOR_SHORTCUT};
    private static final String[] LABELS = {Config.CLOCK_FORMAT_KEY, TvProfile.KEY, HomeWeather.CITY, HomeDesign.KEY};

    private TvBackup() {}

    static void exportSettings(Context context, Uri document, SharedPreferences preferences) throws Exception {
        JSONObject data = new JSONObject().put("format", 1);
        Map<String, ?> current = preferences.getAll();
        for (String[] keys : new String[][]{NUMBERS, FLAGS, LABELS}) {
            for (String key : keys) {
                if (current.containsKey(key)) data.put(key, current.get(key));
            }
        }
        try (OutputStream output = context.getContentResolver().openOutputStream(document, "wt")) {
            if (output == null) throw new IOException("Unable to open backup");
            output.write(data.toString(2).getBytes(StandardCharsets.UTF_8));
        }
    }

    static void importSettings(Context context, Uri document, SharedPreferences preferences) throws Exception {
        JSONObject data;
        try (InputStream input = context.getContentResolver().openInputStream(document);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IOException("Unable to open backup");
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > 16_384) throw new IOException("Backup too large");
                output.write(buffer, 0, count);
            }
            data = new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
        if (data.optInt("format") != 1) throw new IOException("Unknown backup format");
        SharedPreferences.Editor change = preferences.edit();
        for (int i = 0; i < NUMBERS.length; i++) {
            if (!data.has(NUMBERS[i])) continue;
            int value = data.getInt(NUMBERS[i]);
            if (value < MINIMUM[i] || value > MAXIMUM[i]) throw new IOException("Unsupported preference");
            change.putInt(NUMBERS[i], value);
        }
        for (String key : FLAGS) {
            if (data.has(key)) change.putBoolean(key, data.getBoolean(key));
        }
        for (String key : LABELS) {
            if (!data.has(key)) continue;
            String value = data.getString(key);
            if (value.length() > 100) throw new IOException("Unsupported label");
            if (Config.CLOCK_FORMAT_KEY.equals(key) && !Arrays.asList("system", "12", "24").contains(value))
                throw new IOException("Unsupported clock format");
            if (TvProfile.KEY.equals(key) && !Arrays.asList(TvProfile.IDS).contains(value))
                throw new IOException("Unsupported profile");
            if (HomeDesign.KEY.equals(key) && !HomeDesign.valid(value))
                throw new IOException("Unsupported home design");
            change.putString(key, value);
        }
        if (!change.commit()) throw new IOException("Unable to save settings");
    }
}
