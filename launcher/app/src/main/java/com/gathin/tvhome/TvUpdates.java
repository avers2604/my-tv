package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;

final class TvUpdates {
    static final int INSTALL_ACCESS = 43;
    private static final String DEFAULT_FOLDER = "https://disk.yandex.ru/d/SEbm_iB6ylTkXQ";
    private static final String SOURCE = "update_disk_folder";
    private static final String LAST_CHECK = "update_disk_last_check";
    private static final long DAILY_MS = 24 * 60 * 60_000L;
    private static final long RETRY_MS = 30 * 60_000L;
    private static final AtomicBoolean MANUAL_CHECK = new AtomicBoolean();
    private static final AtomicBoolean AUTO_CHECK = new AtomicBoolean();
    private static final AtomicBoolean DOWNLOADING = new AtomicBoolean();

    private TvUpdates() {}

    static boolean configured(Context context) {
        return !folder(context).isEmpty();
    }

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    private static String folder(Context context) {
        return settings(context).getString(SOURCE, DEFAULT_FOLDER);
    }

    static void editFolder(Activity activity, Runnable onChanged) {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://disk.yandex.ru/d/…");
        String currentFolder = folder(activity);
        input.setText(currentFolder.isEmpty() ? DEFAULT_FOLDER : currentFolder);
        FrameLayout holder = new FrameLayout(activity);
        int inset = Math.round(24 * activity.getResources().getDisplayMetrics().density);
        holder.setPadding(inset, 0, inset, 0);
        holder.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.update_source)
                .setMessage(R.string.update_source_help)
                .setView(holder)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.off, (view, which) -> {
                    settings(activity).edit().putString(SOURCE, "").remove(LAST_CHECK).apply();
                    onChanged.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String link = DiskUpdates.folderLink(input.getText().toString());
            if (link == null) {
                input.setError(activity.getString(R.string.update_source_invalid));
                input.requestFocus();
                return;
            }
            settings(activity).edit().putString(SOURCE, link).remove(LAST_CHECK).apply();
            dialog.dismiss();
            onChanged.run();
            check(activity);
        });
    }

    static void check(Activity activity) {
        String link = folder(activity);
        if (link.isEmpty()) {
            toast(activity, R.string.update_source_required);
            return;
        }
        check(activity, link, true);
    }

    static void checkAutomatically(Activity activity) {
        String link = folder(activity);
        if (link.isEmpty() || !activity.hasWindowFocus() || MANUAL_CHECK.get() || DOWNLOADING.get()) return;
        long age = System.currentTimeMillis() - settings(activity).getLong(LAST_CHECK, 0);
        if (age >= 0 && age < DAILY_MS) return;
        check(activity, link, false);
    }

    private static void check(Activity activity, String link, boolean manual) {
        AtomicBoolean busy = manual ? MANUAL_CHECK : AUTO_CHECK;
        if (!busy.compareAndSet(false, true)) return;
        if (!manual) {
            settings(activity).edit().putLong(LAST_CHECK,
                    System.currentTimeMillis() - DAILY_MS + RETRY_MS).apply();
        }
        if (manual) toast(activity, R.string.checking_updates);
        new Thread(() -> {
            try {
                DiskUpdates.Release release = DiskUpdates.latest(link);
                String installed = activity.getPackageManager()
                        .getPackageInfo(activity.getPackageName(), 0).versionName;
                boolean newer = release != null && DiskUpdates.compareVersions(release.version, installed) > 0;
                activity.runOnUiThread(() -> {
                    if (!link.equals(folder(activity))) return;
                    settings(activity).edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply();
                    if (!usable(activity)) return;
                    if (release == null) {
                        if (manual) toast(activity, R.string.update_no_files);
                    } else if (!newer) {
                        if (manual) toast(activity, R.string.update_latest);
                    } else if (manual) {
                        if (activity.hasWindowFocus()) showUpdate(activity, link, release);
                    } else if (activity.hasWindowFocus() && !MANUAL_CHECK.get()) {
                        Toast.makeText(activity, activity.getString(R.string.update_auto_notice, release.version),
                                Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                if (manual) activity.runOnUiThread(() -> toast(activity, R.string.update_error));
            } finally {
                busy.set(false);
            }
        }, "launcher-update-check").start();
    }

    private static void showUpdate(Activity activity, String folder, DiskUpdates.Release release) {
        new AlertDialog.Builder(activity).setTitle(R.string.update_available)
                .setMessage("My TV " + release.version)
                .setPositiveButton(R.string.update_install, (dialog, button) -> download(activity, folder, release))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private static void download(Activity activity, String link, DiskUpdates.Release release) {
        if (!link.equals(folder(activity))) return;
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            try {
                ApkInstaller.requestAccess(activity, INSTALL_ACCESS);
            } catch (RuntimeException e) {
                toast(activity, R.string.not_available);
            }
            return;
        }
        if (!DOWNLOADING.compareAndSet(false, true)) return;
        toast(activity, R.string.downloading_update);
        new Thread(() -> {
            File staged = null;
            boolean posted = false;
            try {
                File directory = new File(activity.getCacheDir(), "updates");
                staged = UpdateStaging.reserve(directory, System.currentTimeMillis());
                if (release.size > directory.getUsableSpace()) throw new IOException("Not enough storage for update");
                DiskUpdates.fetch(link, release, staged);
                verifyApk(activity, staged, release);
                File ready = staged;
                activity.runOnUiThread(() -> install(activity, link, ready));
                posted = true;
            } catch (IllegalArgumentException e) {
                activity.runOnUiThread(() -> toast(activity, R.string.update_wrong_apk));
            } catch (Exception e) {
                activity.runOnUiThread(() -> toast(activity, R.string.update_download_error));
            } finally {
                if (!posted && staged != null) staged.delete();
                DOWNLOADING.set(false);
            }
        }, "launcher-update-apk").start();
    }

    @SuppressWarnings("deprecation")
    private static void verifyApk(Context context, File apk, DiskUpdates.Release release) throws Exception {
        PackageManager packages = context.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo archive = packages.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        PackageInfo installed = packages.getPackageInfo(context.getPackageName(), flags);
        if (archive == null || !installed.packageName.equals(archive.packageName)
                || archive.versionName == null || DiskUpdates.compareVersions(archive.versionName, release.version) != 0
                || versionCode(archive) <= versionCode(installed)
                || !sameSigners(signatures(installed), signatures(archive))) {
            throw new IllegalArgumentException("Invalid update APK");
        }
    }

    @SuppressWarnings("deprecation")
    private static Signature[] signatures(PackageInfo info) {
        if (Build.VERSION.SDK_INT < 28) return info.signatures;
        return info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners();
    }

    private static boolean sameSigners(Signature[] installed, Signature[] update) {
        return installed != null && update != null && installed.length > 0
                && new HashSet<>(Arrays.asList(installed)).equals(new HashSet<>(Arrays.asList(update)));
    }

    @SuppressWarnings("deprecation")
    private static long versionCode(PackageInfo info) {
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private static void install(Activity activity, String link, File apk) {
        if (!usable(activity) || !activity.hasWindowFocus() || !link.equals(folder(activity))) {
            apk.delete();
            return;
        }
        try {
            ApkInstaller.open(activity, apk);
            // The system installer may read asynchronously. Keep this unique file until expiry.
        } catch (RuntimeException e) {
            apk.delete();
            toast(activity, R.string.update_download_error);
        }
    }

    private static boolean usable(Activity activity) {
        return !activity.isFinishing() && !activity.isDestroyed();
    }

    private static void toast(Activity activity, int message) {
        if (usable(activity)) Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
