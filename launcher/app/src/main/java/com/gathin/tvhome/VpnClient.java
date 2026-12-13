package com.gathin.tvhome;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;

/** v2rayNG exposes Tasker automation. Other clients can be opened through their launcher entry. */
final class VpnClient {
    static final String V2RAY_NG = "com.v2ray.ang";
    static final String V2RAY_TUN = "com.v2raytun.android";
    private static final String TASKER_ACTION = "com.twofortyfouram.locale.intent.action.FIRE_SETTING";
    private static final ComponentName RECEIVER =
            new ComponentName(V2RAY_NG, V2RAY_NG + ".receiver.TaskerReceiver");

    private VpnClient() {}

    static Intent launch(PackageManager manager, String configured) {
        if (!configured.isEmpty()) return OpenOnStart.intent(manager, configured);
        Intent launch = OpenOnStart.intent(manager, V2RAY_NG);
        return launch != null ? launch : OpenOnStart.intent(manager, V2RAY_TUN);
    }

    static boolean request(Context context, Intent client, boolean connect) {
        if (client == null || client.getComponent() == null
                || !V2RAY_NG.equals(client.getComponent().getPackageName())) return false;
        Intent command = new Intent(TASKER_ACTION).setComponent(RECEIVER);
        boolean supported = false;
        for (ResolveInfo match : context.getPackageManager()
                .queryBroadcastReceivers(new Intent(TASKER_ACTION).setPackage(V2RAY_NG), 0)) {
            ActivityInfo info = match.activityInfo;
            if (info != null && info.exported && info.permission == null
                    && RECEIVER.getClassName().equals(info.name)) {
                supported = true;
                break;
            }
        }
        if (!supported) return false;
        Bundle settings = new Bundle();
        settings.putBoolean("tasker_extra_bundle_switch", connect);
        settings.putString("tasker_extra_bundle_guid", "Default");
        command.putExtra("com.twofortyfouram.locale.intent.extra.BUNDLE", settings);
        try {
            context.sendBroadcast(command);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }
}
