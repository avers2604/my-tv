package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

final class TvUpdates {
    static final int INSTALL_ACCESS = 43;
    private static final String REPOSITORY = "avers2604/my-tv";
    private static final String ASSET = "my-tv-launcher.apk";
    private static final AtomicBoolean BUSY = new AtomicBoolean();

    private TvUpdates() {}

    static void check(Activity activity) {
        run(activity, R.string.checking_updates, () -> {
            JSONObject release = HomeWeather.json("https://api.github.com/repos/" + REPOSITORY + "/releases/latest");
            String tag = release.getString("tag_name");
            String installed = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
            if (!newer(tag, installed)) {
                activity.runOnUiThread(() -> toast(activity, R.string.update_latest));
                return;
            }
            JSONArray assets = release.getJSONArray("assets");
            String url = null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                if (ASSET.equals(asset.optString("name"))) url = asset.getString("browser_download_url");
            }
            if (url == null || !url.equals("https://github.com/" + REPOSITORY + "/releases/download/" + tag + "/" + ASSET))
                throw new IOException("Unexpected release asset");
            String location = url;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                new AlertDialog.Builder(activity).setTitle(R.string.update_available)
                        .setMessage(tag)
                        .setPositiveButton(R.string.update_install, (dialog, button) -> download(activity, location))
                        .setNegativeButton(android.R.string.cancel, null).show();
            });
        });
    }

    private static boolean newer(String available, String installed) {
        int[] next = version(available);
        int[] current = version(installed);
        for (int i = 0; i < next.length; i++) {
            if (next[i] != current[i]) return next[i] > current[i];
        }
        return false;
    }

    private static int[] version(String version) {
        if (version == null || !version.matches("v?[0-9]{1,6}(\\.[0-9]{1,6}){1,2}"))
            throw new IllegalArgumentException("Invalid release version");
        String[] parts = version.replaceFirst("^v", "").split("\\.");
        int[] parsed = new int[3];
        for (int i = 0; i < parts.length; i++) parsed[i] = Integer.parseInt(parts[i]);
        return parsed;
    }

    private static void download(Activity activity, String url) {
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            try {
                activity.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName())), INSTALL_ACCESS);
            } catch (RuntimeException e) {
                toast(activity, R.string.not_available);
            }
            return;
        }
        run(activity, R.string.downloading_update, () -> {
            File directory = new File(activity.getCacheDir(), "updates");
            if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Could not create update directory");
            File temporary = File.createTempFile("update-", ".apk", directory);
            File apk = new File(directory, ASSET);
            try {
                fetch(url, temporary);
                PackageManager packages = activity.getPackageManager();
                PackageInfo archive = packages.getPackageArchiveInfo(temporary.getAbsolutePath(), 0);
                if (archive == null || !activity.getPackageName().equals(archive.packageName)
                        || versionCode(archive) <= versionCode(packages.getPackageInfo(activity.getPackageName(), 0)))
                    throw new IOException("Wrong APK");
                if (!temporary.renameTo(apk)) throw new IOException("Could not move update");
            } finally {
                temporary.delete();
            }
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                try {
                    Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".updates", apk);
                    // Android's installer validates the update signature and asks the user before replacing the app.
                    activity.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,
                            "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                } catch (RuntimeException e) {
                    toast(activity, R.string.update_error);
                }
            });
        });
    }

    @SuppressWarnings("deprecation")
    private static long versionCode(PackageInfo info) {
        return android.os.Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private static void fetch(String source, File destination) throws IOException {
        URL address = new URL(source);
        for (int hop = 0; hop <= 3; hop++) {
            String host = address.getHost();
            if (!"https".equals(address.getProtocol()) || !("github.com".equals(host)
                    || "release-assets.githubusercontent.com".equals(host) || "objects.githubusercontent.com".equals(host)))
                throw new IOException("Unexpected download host");
            HttpURLConnection connection = (HttpURLConnection) address.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            try {
                int status = connection.getResponseCode();
                if (status >= 300 && status < 400) {
                    String redirect = connection.getHeaderField("Location");
                    if (redirect == null) throw new IOException("Missing download redirect");
                    address = new URL(address, redirect);
                    continue;
                }
                if (status != 200) throw new IOException("Unexpected download response");
                try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[8192];
                    int total = 0;
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > 16 * 1024 * 1024) throw new IOException("Update is too large");
                        output.write(buffer, 0, count);
                    }
                }
                return;
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many download redirects");
    }

    private static void run(Activity activity, int status, Task task) {
        if (!BUSY.compareAndSet(false, true)) return;
        toast(activity, status);
        new Thread(() -> {
            try {
                task.run();
            } catch (Exception e) {
                activity.runOnUiThread(() -> toast(activity, R.string.update_error));
            } finally {
                BUSY.set(false);
            }
        }, "launcher-updates").start();
    }

    private static void toast(Activity activity, int message) {
        if (!activity.isFinishing() && !activity.isDestroyed())
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }

    private interface Task {
        void run() throws Exception;
    }
}
