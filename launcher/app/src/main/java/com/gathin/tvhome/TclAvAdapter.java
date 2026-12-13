package com.gathin.tvhome;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.os.Build;

/** Read-only firmware discovery. Never invokes an undocumented service or hardware setter. */
final class TclAvAdapter {
    private static final String TCL = "com.tcl.settings";
    private static final String SIDE_PANEL = "com.tcl.settings.SHOW_WINDOW";
    private TclAvAdapter() {}

    static void appendReport(Context context, StringBuilder out) {
        TclPlatform family = TclPlatform.detect(Build.MANUFACTURER, Build.BRAND,
                Build.DISPLAY, Build.PRODUCT, Build.DEVICE, Build.BOARD, Build.HARDWARE);
        out.append(context.getString(R.string.av_cap_platform)).append(": ")
                .append(family == TclPlatform.UNKNOWN
                        ? context.getString(R.string.av_cap_platform_unknown) : family.name())
                .append('\n');
        out.append(context.getString(R.string.av_cap_platform_note)).append('\n');
        PackageManager pm = context.getPackageManager();
        describe(context, out, "TCL / DISPLAY_SETTINGS", pm.resolveActivity(
                new Intent(Settings.ACTION_DISPLAY_SETTINGS).setPackage(TCL),
                PackageManager.MATCH_DEFAULT_ONLY), false);
        describe(context, out, "TCL / SOUND_SETTINGS", pm.resolveActivity(
                new Intent(Settings.ACTION_SOUND_SETTINGS).setPackage(TCL),
                PackageManager.MATCH_DEFAULT_ONLY), false);
        describe(context, out, context.getString(R.string.quick_picture),
                pm.resolveActivity(SystemSettings.displayIntent(context), 0), false);
        describe(context, out, context.getString(R.string.quick_sound),
                pm.resolveActivity(SystemSettings.soundIntent(context), 0), false);
        describe(context, out, context.getString(R.string.av_cap_tcl_service),
                pm.resolveService(new Intent(SIDE_PANEL).setPackage(TCL), 0), true);
        out.append(context.getString(R.string.av_cap_route_note)).append('\n');
    }

    private static void describe(Context context, StringBuilder out, String title,
                                 ResolveInfo result, boolean service) {
        ComponentInfo info = result == null ? null : service ? result.serviceInfo : result.activityInfo;
        out.append(title).append(": ");
        if (info == null) {
            out.append(context.getString(R.string.av_cap_route_missing)).append('\n');
            return;
        }
        String permission = service ? result.serviceInfo.permission : result.activityInfo.permission;
        boolean system = info.applicationInfo != null
                && (info.applicationInfo.flags & (ApplicationInfo.FLAG_SYSTEM
                | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        boolean accessible = system && info.exported && info.enabled && info.applicationInfo.enabled
                && (permission == null || context.checkSelfPermission(permission)
                == PackageManager.PERMISSION_GRANTED);
        out.append(context.getString(accessible ? R.string.av_cap_route_accessible
                : R.string.av_cap_route_restricted)).append('\n')
                .append(AvCapabilityFormat.safe(new ComponentName(info.packageName, info.name)
                        .flattenToShortString())).append('\n');
    }
}
