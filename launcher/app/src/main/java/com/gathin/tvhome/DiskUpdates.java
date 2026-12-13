package com.gathin.tvhome;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lists and downloads APKs from a public Yandex Disk folder. */
final class DiskUpdates {
    private static final String API = "https://cloud-api.yandex.net/v1/disk/public/resources";
    private static final int PAGE_SIZE = 100;
    private static final int MAX_FILES = 1000;
    private static final long MAX_APK_BYTES = 16 * 1024 * 1024;
    private static final Pattern FILE_NAME = Pattern.compile("my-tv-([0-9]{1,6}(?:\\.[0-9]{1,6}){1,2})\\.apk");
    private static final Pattern VERSION = Pattern.compile("[0-9]{1,6}(?:\\.[0-9]{1,6}){1,2}");

    private DiskUpdates() {}

    static String folderLink(String value) {
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost();
            if (!safeHttps(uri) || host == null || uri.getRawPath() == null) return null;
            host = host.toLowerCase(Locale.ROOT);
            if (!host.equals("disk.yandex.ru") && !host.equals("disk.yandex.com") && !host.equals("yadi.sk"))
                return null;
            String path = uri.getRawPath();
            if (!path.matches("/d/[A-Za-z0-9_-]{1,128}/?")) return null;
            return "https://" + host + (path.endsWith("/") ? path.substring(0, path.length() - 1) : path);
        } catch (URISyntaxException e) {
            return null;
        }
    }

    static Release latest(String folder) throws Exception {
        Release latest = null;
        for (ApkFile apk : listApks(folder)) {
            Release candidate = Release.from("file", apk.file, apk.size, apk.sha256);
            if (candidate == null) continue;
            if (latest == null || compareVersions(candidate.version, latest.version) > 0) latest = candidate;
        }
        return latest;
    }

    static List<ApkFile> listApks(String folder) throws Exception {
        String query = "?public_key=" + encode(folder);
        List<ApkFile> apks = new ArrayList<>();
        int offset = 0;
        while (offset < MAX_FILES) {
            JSONObject response = HomeWeather.json(API + query + "&limit=" + PAGE_SIZE + "&offset=" + offset
                    + "&fields=type,_embedded.total,_embedded.items.name,_embedded.items.type,"
                    + "_embedded.items.size,_embedded.items.sha256");
            if (!"dir".equals(response.optString("type"))) throw new IOException("An update folder is required");
            JSONObject listing = response.getJSONObject("_embedded");
            JSONArray files = listing.getJSONArray("items");
            for (int i = 0; i < files.length(); i++) {
                JSONObject item = files.getJSONObject(i);
                ApkFile apk = ApkFile.from(item.optString("type"), item.optString("name"),
                        item.optLong("size", -1), item.optString("sha256"));
                if (apk != null) apks.add(apk);
            }
            offset += files.length();
            if (files.length() == 0 || offset >= listing.getLong("total")) return apks;
        }
        throw new IOException("Too many files in the update folder");
    }

    static int compareVersions(String first, String second) {
        if (!VERSION.matcher(first).matches() || !VERSION.matcher(second).matches())
            throw new IllegalArgumentException("Invalid launcher version");
        String[] left = first.split("\\.");
        String[] right = second.split("\\.");
        for (int i = 0; i < 3; i++) {
            int a = i < left.length ? Integer.parseInt(left[i]) : 0;
            int b = i < right.length ? Integer.parseInt(right[i]) : 0;
            if (a != b) return Integer.compare(a, b);
        }
        return 0;
    }

    static void fetch(String folder, ApkFile apk, File destination) throws Exception {
        JSONObject link = HomeWeather.json(API + "/download?public_key=" + encode(folder)
                + "&path=" + encode("/" + apk.file));
        URL address = new URL(link.getString("href"));
        for (int hop = 0; hop <= 3; hop++) {
            if (!downloadAddress(address.toURI())) throw new IOException("Unexpected Yandex Disk download host");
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
                if (status != 200) throw new IOException("Yandex Disk download failed");
                writeVerified(connection, apk, destination);
                return;
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many download redirects");
    }

    private static void writeVerified(HttpURLConnection connection, ApkFile apk, File destination) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        long total = 0;
        try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Download cancelled");
                total += count;
                if (total > apk.size) throw new IOException("Unexpected APK size");
                sha256.update(buffer, 0, count);
                output.write(buffer, 0, count);
            }
        }
        if (total != apk.size) throw new IOException("Incomplete APK");
        if (!apk.sha256.isEmpty()) {
            StringBuilder digest = new StringBuilder(64);
            for (byte value : sha256.digest()) {
                digest.append(Character.forDigit((value & 255) >>> 4, 16))
                        .append(Character.forDigit(value & 15, 16));
            }
            if (!apk.sha256.equalsIgnoreCase(digest.toString())) throw new IOException("APK checksum mismatch");
        }
    }

    static boolean downloadAddress(URI uri) {
        if (!safeHttps(uri) || uri.getHost() == null) return false;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return domain(host, "disk.yandex.ru") || domain(host, "disk.yandex.com")
                || domain(host, "disk.yandex.net") || domain(host, "storage.yandex.net");
    }

    private static boolean safeHttps(URI uri) {
        return "https".equalsIgnoreCase(uri.getScheme()) && uri.getUserInfo() == null
                && (uri.getPort() == -1 || uri.getPort() == 443);
    }

    private static boolean domain(String host, String suffix) {
        return host.equals(suffix) || host.endsWith("." + suffix);
    }

    private static String encode(String value) throws IOException {
        return URLEncoder.encode(value, "UTF-8");
    }

    static class ApkFile {
        final String file;
        final long size;
        final String sha256;

        private ApkFile(String file, long size, String sha256) {
            this.file = file;
            this.size = size;
            this.sha256 = sha256;
        }

        static ApkFile from(String type, String file, long size, String sha256) {
            if (!"file".equals(type) || !file.toLowerCase(Locale.ROOT).endsWith(".apk") || file.length() <= 4
                    || file.indexOf('/') >= 0 || file.indexOf('\0') >= 0 || size <= 0
                    || (!sha256.isEmpty() && !sha256.matches("[0-9a-fA-F]{64}"))) return null;
            return new ApkFile(file, size, sha256);
        }
    }

    static final class Release extends ApkFile {
        final String version;

        private Release(String version, String file, long size, String sha256) {
            super(file, size, sha256);
            this.version = version;
        }

        static Release from(String type, String file, long size, String sha256) {
            Matcher match = FILE_NAME.matcher(file);
            if (!"file".equals(type) || !match.matches() || size <= 0 || size > MAX_APK_BYTES
                    || (!sha256.isEmpty() && !sha256.matches("[0-9a-fA-F]{64}"))) return null;
            return new Release(match.group(1), file, size, sha256);
        }
    }
}
