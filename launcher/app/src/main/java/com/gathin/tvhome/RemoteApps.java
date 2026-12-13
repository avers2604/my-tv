package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.widget.Toast;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Local picker using the already declared TV and phone launcher queries. */
final class RemoteApps {
    private RemoteApps() {}
    private static final class Entry {
        final String pkg, label;
        final boolean tv;
        Entry(String pkg, String label, boolean tv) {
            this.pkg = pkg; this.label = label; this.tv = tv;
        }
    }

    static void pick(Activity activity, Consumer<String> selected, Runnable back) {
        PackageManager pm = activity.getPackageManager();
        List<Entry> entries = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        collect(activity, pm, Intent.CATEGORY_LEANBACK_LAUNCHER, true, seen, entries);
        collect(activity, pm, Intent.CATEGORY_LAUNCHER, false, seen, entries);
        Collator collator = Collator.getInstance();
        entries.sort((a, b) -> {
            if (a.tv != b.tv) return a.tv ? -1 : 1;
            int byName = collator.compare(a.label, b.label);
            return byName != 0 ? byName : a.pkg.compareTo(b.pkg);
        });
        String[] rows = new String[entries.size()];
        for (int i = 0; i < rows.length; i++) {
            Entry e = entries.get(i);
            rows[i] = e.label + (e.tv ? "" : " · " + activity.getString(R.string.remote_edit_phone_app))
                    + "\n" + e.pkg;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(R.string.remote_edit_apps)
                .setNegativeButton(android.R.string.cancel, (d, w) -> back.run())
                .setOnCancelListener(d -> back.run());
        if (rows.length == 0) builder.setMessage(R.string.remote_edit_no_apps);
        else builder.setItems(rows, (d, i) -> selected.accept(RemoteAppTarget.of(entries.get(i).pkg)));
        builder.show();
    }

    private static void collect(Context c, PackageManager pm, String category, boolean tv,
                                Set<String> seen, List<Entry> entries) {
        try {
            for (ResolveInfo info : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0)) {
                if (info.activityInfo == null || !info.activityInfo.enabled || !info.activityInfo.exported) continue;
                String pkg = info.activityInfo.packageName;
                if (pkg == null || pkg.equals(c.getPackageName()) || RemoteAppTarget.of(pkg) == null
                        || seen.contains(pkg) || OpenOnStart.intent(pm, pkg) == null) continue;
                CharSequence name = info.loadLabel(pm);
                seen.add(pkg);
                entries.add(new Entry(pkg, name == null ? pkg : AvCapabilityFormat.safe(name.toString()), tv));
            }
        } catch (RuntimeException unavailable) {
            // Retain results from the other launcher category on vendor firmware.
        }
    }

    static String label(Context context, String target) {
        String pkg = RemoteAppTarget.packageName(target);
        if (pkg == null) return context.getString(R.string.not_available);
        try {
            PackageManager pm = context.getPackageManager();
            if (OpenOnStart.intent(pm, pkg) != null)
                return AvCapabilityFormat.safe(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString());
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) { }
        return context.getString(R.string.remote_edit_missing_app, pkg);
    }

    static void launch(Context context, String target) {
        String pkg = RemoteAppTarget.packageName(target);
        if (pkg != null && !pkg.equals(context.getPackageName())) {
            try {
                Intent intent = OpenOnStart.intent(context.getPackageManager(), pkg);
                if (intent != null) {
                    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return;
                }
            } catch (RuntimeException ignored) { }
        }
        Toast.makeText(context, R.string.not_available, Toast.LENGTH_SHORT).show();
    }
}
