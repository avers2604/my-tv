package com.gathin.tvhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.os.Build;
import android.view.Display;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** One-shot read-only report. Does not instantiate effects or inspect another app's audio session. */
final class AvDiagnostics {
    private AvDiagnostics() {}

    static void show(Activity activity) {
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(R.string.av_capabilities)
                .setMessage(activity.getString(R.string.av_cap_loading))
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.show();
        Context app = activity.getApplicationContext();
        @SuppressWarnings("deprecation") Display display = activity.getWindowManager().getDefaultDisplay();
        // Native audio service queries can be slow on budget TVs. One worker only per visible request.
        new Thread(() -> {
            String result = report(app, display);
            activity.runOnUiThread(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed() && dialog.isShowing())
                    dialog.setMessage(result);
            });
        }, "mytv-av-probe").start();
    }

    private static String report(Context c, Display display) {
        StringBuilder out = new StringBuilder();
        out.append(AvCapabilityFormat.safe(Build.MANUFACTURER)).append(' ')
                .append(AvCapabilityFormat.safe(Build.MODEL)).append('\n')
                .append("Android ").append(Build.VERSION.RELEASE).append(" / API ")
                .append(Build.VERSION.SDK_INT).append('\n')
                .append("ABI: ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append('\n')
                .append(c.getString(R.string.av_cap_firmware)).append(": ")
                .append(AvCapabilityFormat.safe(Build.DISPLAY)).append('\n');
        try {
            ActivityManager am = c.getSystemService(ActivityManager.class);
            if (am != null) {
                ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(info);
                out.append("RAM: ").append(info.totalMem / 1048576L).append(" MiB\n")
                        .append("low-RAM: ").append(am.isLowRamDevice()).append('\n');
            }
            out.append(c.getString(R.string.performance_mode_title)).append(": ")
                    .append(c.getString(PerformanceMode.isLite(c) ? R.string.performance_lite
                            : R.string.performance_normal)).append('\n');
        } catch (RuntimeException e) { unavailable(c, out); }

        out.append('\n').append(c.getString(R.string.av_cap_pip)).append('\n');
        try {
            boolean reported=c.getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE);
            out.append(c.getString(R.string.av_cap_pip_feature)).append(": ")
                .append(c.getString(reported?R.string.av_cap_reported:R.string.av_cap_none)).append('\n');
            out.append(c.getString(Build.VERSION.SDK_INT>=34&&reported?R.string.av_cap_pip_candidate:R.string.av_cap_pip_legacy)).append('\n');
        } catch (RuntimeException unavailable) { unavailable(c,out); }
        out.append(c.getString(R.string.av_cap_pip_limit)).append('\n');

        out.append('\n').append(c.getString(R.string.av_cap_display)).append('\n');
        try {
            if (display != null) {
                Display.Mode mode = display.getMode();
                out.append(modeLabel(mode)).append('\n');
                Set<String> modes = new LinkedHashSet<>();
                for (Display.Mode supported : display.getSupportedModes()) modes.add(modeLabel(supported));
                out.append(c.getString(R.string.av_cap_modes)).append(": ")
                        .append(String.join(", ", modes)).append('\n');
                @SuppressWarnings("deprecation") Display.HdrCapabilities caps = display.getHdrCapabilities();
                String hdr = AvCapabilityFormat.hdr(caps == null ? null : caps.getSupportedHdrTypes());
                out.append("HDR: ").append(hdr.isEmpty() ? c.getString(R.string.av_cap_none) : hdr).append('\n');
            } else unavailable(c, out);
        } catch (RuntimeException e) { unavailable(c, out); }

        out.append('\n').append(c.getString(R.string.av_cap_outputs)).append('\n');
        try {
            AudioManager audio = c.getSystemService(AudioManager.class);
            if (audio != null) {
                AudioDeviceInfo[] devices = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
                if (devices == null || devices.length == 0) unavailable(c, out);
                else for (AudioDeviceInfo d : devices) {
                    out.append(AvCapabilityFormat.output(d.getType())).append(" | Hz: ");
                    int[] rates = d.getSampleRates();
                    out.append(rates == null || rates.length == 0 ? "—" : Arrays.toString(rates));
                    out.append(" | ch: ");
                    int[] counts = d.getChannelCounts();
                    out.append(counts == null || counts.length == 0 ? "—" : Arrays.toString(counts)).append('\n');
                }
            } else unavailable(c, out);
        } catch (RuntimeException e) { unavailable(c, out); }

        out.append('\n').append(c.getString(R.string.av_cap_effects)).append('\n');
        try {
            AudioEffect.Descriptor[] effects = AudioEffect.queryEffects();
            if (effects == null) unavailable(c, out);
            else {
                effect(c, out, effects, AudioEffect.EFFECT_TYPE_EQUALIZER, "Equalizer");
                effect(c, out, effects, AudioEffect.EFFECT_TYPE_BASS_BOOST, "Bass Boost");
                effect(c, out, effects, AudioEffect.EFFECT_TYPE_VIRTUALIZER, "Virtualizer");
                if (Build.VERSION.SDK_INT >= 28)
                    effect(c, out, effects, AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING, "DynamicsProcessing");
                else out.append("DynamicsProcessing: API 28+\n");
                out.append('\n').append(c.getString(R.string.av_cap_engines)).append('\n');
                int count = 0;
                for (AudioEffect.Descriptor d : effects) {
                    if (d == null) continue;
                    if (count++ >= 40) { out.append("…\n"); break; }
                    out.append(AvCapabilityFormat.safe(d.name)).append(" / ")
                            .append(AvCapabilityFormat.safe(d.implementor)).append('\n');
                }
            }
        } catch (RuntimeException | LinkageError e) { unavailable(c, out); }
        out.append('\n').append(c.getString(R.string.av_cap_native_routes)).append('\n');
        try {
            TclAvAdapter.appendReport(c, out);
        } catch (RuntimeException e) { unavailable(c, out); }
        out.append('\n').append(c.getString(R.string.av_cap_limit));
        return out.toString();
    }

    private static void effect(Context c, StringBuilder out, AudioEffect.Descriptor[] effects, UUID type, String name) {
        boolean found = false;
        for (AudioEffect.Descriptor effect : effects)
            if (effect != null && type.equals(effect.type)) { found = true; break; }
        out.append(name).append(": ").append(c.getString(found ? R.string.av_cap_reported
                : R.string.av_cap_none)).append('\n');
    }

    private static String modeLabel(Display.Mode mode) {
        return String.format(Locale.ROOT, "%d×%d @ %.2f Hz",
                mode.getPhysicalWidth(), mode.getPhysicalHeight(), mode.getRefreshRate());
    }
    private static void unavailable(Context c, StringBuilder out) {
        out.append(c.getString(R.string.av_cap_unknown)).append('\n');
    }
}
