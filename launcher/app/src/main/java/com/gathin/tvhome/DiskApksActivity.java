package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.Formatter;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class DiskApksActivity extends Activity {
    private static final String FOLDER = "https://disk.yandex.ru/d/3TEFLhnRFxLCUA";
    private static final int INSTALL_ACCESS = 1;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private AlertDialog dialog;
    private DiskUpdates.ApkFile awaitingAccess;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        load();
    }

    private void load() {
        showProgress(getString(R.string.disk_apks_loading));
        worker.execute(() -> {
            try {
                List<DiskUpdates.ApkFile> apks = DiskUpdates.listApks(FOLDER);
                apks.sort(Comparator.comparing(apk -> apk.file, String.CASE_INSENSITIVE_ORDER));
                runOnUiThread(() -> showFiles(apks));
            } catch (Exception e) {
                runOnUiThread(() -> showMessage(R.string.disk_apks_load_error));
            }
        });
    }

    private void showFiles(List<DiskUpdates.ApkFile> apks) {
        if (apks.isEmpty()) {
            showMessage(R.string.disk_apks_empty);
            return;
        }
        CharSequence[] labels = new CharSequence[apks.size()];
        for (int i = 0; i < labels.length; i++) {
            DiskUpdates.ApkFile apk = apks.get(i);
            labels[i] = getString(R.string.disk_apks_entry, apk.file, Formatter.formatFileSize(this, apk.size));
        }
        show(builder().setItems(labels, (window, index) -> select(apks.get(index)))
                .setNegativeButton(android.R.string.cancel, (window, which) -> finish()));
    }

    private void select(DiskUpdates.ApkFile apk) {
        if (getPackageManager().canRequestPackageInstalls()) {
            download(apk);
            return;
        }
        awaitingAccess = apk;
        try {
            ApkInstaller.requestAccess(this, INSTALL_ACCESS);
        } catch (RuntimeException unavailable) {
            awaitingAccess = null;
            showMessage(R.string.not_available);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != INSTALL_ACCESS || awaitingAccess == null) return;
        DiskUpdates.ApkFile apk = awaitingAccess;
        awaitingAccess = null;
        if (getPackageManager().canRequestPackageInstalls()) download(apk);
        else load();
    }

    private void download(DiskUpdates.ApkFile apk) {
        showProgress(getString(R.string.disk_apks_downloading, apk.file));
        worker.execute(() -> {
            File temporary = null;
            try {
                File directory = new File(getCacheDir(), "apk-catalog");
                if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create APK cache");
                long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1);
                File[] old = directory.listFiles(file -> file.lastModified() < cutoff);
                if (old != null) for (File file : old) file.delete();
                if (apk.size > directory.getUsableSpace()) throw new IOException("Not enough storage for APK");
                temporary = File.createTempFile("tv-", ".apk", directory);
                DiskUpdates.fetch(FOLDER, apk, temporary);
                if (getPackageManager().getPackageArchiveInfo(temporary.getAbsolutePath(), 0) == null) {
                    showOnUiThread(R.string.disk_apks_invalid);
                    return;
                }
                File ready = temporary;
                runOnUiThread(() -> install(ready));
                temporary = null;
            } catch (Exception e) {
                showOnUiThread(R.string.disk_apks_download_error);
            } finally {
                if (temporary != null) temporary.delete();
            }
        });
    }

    private void install(File ready) {
        if (isFinishing() || isDestroyed()) {
            ready.delete();
            return;
        }
        try {
            ApkInstaller.open(this, ready);
            finish();
        } catch (RuntimeException unavailable) {
            ready.delete();
            showMessage(R.string.not_available);
        }
    }

    private void showOnUiThread(int message) {
        runOnUiThread(() -> showMessage(message));
    }

    private AlertDialog.Builder builder() {
        return new AlertDialog.Builder(this).setTitle(R.string.disk_apks).setOnCancelListener(window -> finish());
    }

    private void showProgress(String message) {
        show(builder().setMessage(message).setNegativeButton(android.R.string.cancel, (window, which) -> finish()));
    }

    private void showMessage(int message) {
        show(builder().setMessage(message).setPositiveButton(android.R.string.ok, (window, which) -> finish()));
    }

    private void show(AlertDialog.Builder builder) {
        if (isFinishing() || isDestroyed()) return;
        if (dialog != null) dialog.dismiss();
        dialog = builder.show();
    }

    @Override protected void onDestroy() {
        if (dialog != null) dialog.dismiss();
        worker.shutdownNow();
        super.onDestroy();
    }
}
