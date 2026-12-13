package com.gathin.tvhome;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.ImageDecoder;
import android.graphics.drawable.Drawable;
import android.media.tv.TvContract.WatchNextPrograms;
import android.media.tv.TvContract.PreviewPrograms;
import android.net.Uri;
import android.os.Build;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The newest resume entry that a TV app explicitly shared with Android TV. */
final class Watching {
    static final String READ_LISTINGS = "android.permission.READ_TV_LISTINGS";
    static final String SHOW_SHARED = "show_shared_watch_next";
    static final String SHOW_PREVIEWS = "show_app_previews";
    private static final int MAX_PREVIEWS = 5;
    private static final android.util.LruCache<String, android.graphics.Bitmap> COVERS = new android.util.LruCache<String, android.graphics.Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String key, android.graphics.Bitmap image) { return image.getAllocationByteCount(); }
    };
    private static final String[] PREVIEW_COLUMNS = {
            PreviewPrograms.COLUMN_PACKAGE_NAME, PreviewPrograms.COLUMN_TITLE,
            PreviewPrograms.COLUMN_INTENT_URI, PreviewPrograms.COLUMN_POSTER_ART_URI,
            PreviewPrograms.COLUMN_THUMBNAIL_URI
    };
    private static final String[] COLUMNS = {
            WatchNextPrograms.COLUMN_PACKAGE_NAME, WatchNextPrograms.COLUMN_TITLE,
            WatchNextPrograms.COLUMN_INTENT_URI, WatchNextPrograms.COLUMN_POSTER_ART_URI,
            WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE, WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
            WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, WatchNextPrograms.COLUMN_DURATION_MILLIS
    };

    final String title;
    final String source;
    final Intent target;
    final Drawable art;
    final Drawable cover;
    final long position;
    final long duration;

    private Watching(String title, String source, Intent target, Drawable cover, Drawable art, long position, long duration) {
        this.title = title;
        this.source = source;
        this.target = target;
        this.art = art;
        this.cover = cover;
        this.position = position;
        this.duration = duration;
    }

    static boolean sharedEnabled(Context context) {
        return enabled(context, SHOW_SHARED);
    }

    static boolean enabled(Context context, String key) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getBoolean(key, false)
                && context.checkSelfPermission(READ_LISTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    static List<Watching> load(Context context) {
        Watching shared = sharedEnabled(context) ? readShared(context) : null;
        return shared == null ? Collections.emptyList() : Collections.singletonList(shared);
    }

    static List<Watching> loadPreviews(Context context, String selectedPackage) {
        if (selectedPackage == null || !enabled(context, SHOW_PREVIEWS)) return Collections.emptyList();
        PackageManager manager = context.getPackageManager();
        String label;
        try {
            label = manager.getApplicationLabel(manager.getApplicationInfo(selectedPackage, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return Collections.emptyList();
        }
        List<Watching> results = new ArrayList<>(MAX_PREVIEWS);
        // The TV provider applies cross-app visibility to preview rows. Filtering by package is done here
        // because ordinary readers may not supply a SQL selection for other apps' entries.
        try (Cursor cursor = context.getContentResolver()
                .query(PreviewPrograms.CONTENT_URI, PREVIEW_COLUMNS, null, null, null)) {
            while (cursor != null && results.size() < MAX_PREVIEWS && !Thread.currentThread().isInterrupted()
                    && cursor.moveToNext()) {
                if (!selectedPackage.equals(cursor.getString(0))) continue;
                String title = cursor.getString(1);
                if (title == null || title.trim().isEmpty()) continue;
                Intent target = publishedIntent(selectedPackage, cursor.getString(2));
                if (target == null || target.resolveActivity(manager) == null
                        || results.stream().anyMatch(card -> target.filterEquals(card.target))) continue;
                Drawable art = sharedPoster(context, cursor.getString(4));
                if (art == null) art = sharedPoster(context, cursor.getString(3));
                Drawable icon = art == null ? appIcon(manager, selectedPackage) : art;
                results.add(new Watching(title, label, target, art, icon, 0, 0));
            }
        } catch (RuntimeException e) {
            return Collections.emptyList();
        }
        return results;
    }

    private static Drawable appIcon(PackageManager manager, String packageName) {
        try {
            return manager.getApplicationIcon(packageName);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static Watching readShared(Context context) {
        long latest = Long.MIN_VALUE;
        String title = null;
        String owner = null;
        String poster = null;
        Intent target = null;
        long position = 0;
        long duration = 0;
        try (Cursor cursor = context.getContentResolver().query(WatchNextPrograms.CONTENT_URI, COLUMNS, null, null, null)) {
            if (cursor == null) return null;
            while (cursor.moveToNext() && !Thread.currentThread().isInterrupted()) {
                if (cursor.isNull(4) || cursor.getInt(4) != WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
                        || cursor.getLong(5) <= latest || !unfinished(cursor.getLong(6), cursor.getLong(7))) continue;
                String app = cursor.getString(0);
                String name = cursor.getString(1);
                if (app == null || app.equals(context.getPackageName()) || name == null || name.trim().isEmpty()) continue;
                Intent launch = publishedIntent(app, cursor.getString(2));
                if (launch == null || launch.resolveActivity(context.getPackageManager()) == null) continue;
                latest = cursor.getLong(5);
                title = name;
                owner = app;
                target = launch;
                poster = cursor.getString(3);
                position = cursor.getLong(6);
                duration = cursor.getLong(7);
            }
        } catch (RuntimeException e) {
            // Some TV firmwares omit Watch Next or expose it only to the stock Home.
            return null;
        }
        if (target == null) return null;
        PackageManager manager = context.getPackageManager();
        Drawable art = sharedPoster(context, poster);
        Drawable cover = art;
        String label = owner;
        try {
            label = manager.getApplicationLabel(manager.getApplicationInfo(owner, 0)).toString();
            if (art == null) art = manager.getApplicationIcon(owner);
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return new Watching(title, label, target, cover, art, position, duration);
    }

    /** A provider row may open a normal deep link in its publishing app. Its flags and extras aren't forwarded. */
    static Intent publishedIntent(String owner, String raw) {
        if (raw == null || raw.isEmpty()) return null;
        try {
            Intent parsed = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME);
            Uri data = parsed.getData();
            if (data == null || !Intent.ACTION_VIEW.equals(parsed.getAction()) || parsed.getSelector() != null
                    || !usableScheme(data.getScheme()) || !publisherMatches(owner, parsed.getPackage(),
                    parsed.getComponent() == null ? null : parsed.getComponent().getPackageName())) return null;
            return new Intent(Intent.ACTION_VIEW, data).setPackage(owner).setComponent(parsed.getComponent());
        } catch (URISyntaxException | RuntimeException e) {
            return null;
        }
    }

    static boolean publisherMatches(String owner, String namedPackage, String componentPackage) {
        return owner != null && !owner.isEmpty() && (namedPackage == null || owner.equals(namedPackage))
                && (componentPackage == null || owner.equals(componentPackage));
    }

    static boolean usableScheme(String scheme) {
        return scheme != null && !scheme.equalsIgnoreCase("file") && !scheme.equalsIgnoreCase("intent");
    }

    static int percent(long position, long duration) {
        if (position <= 0 || duration <= 0) return 0;
        return (int) Math.min(100, 100.0 * position / duration);
    }

    static boolean unfinished(long position, long duration) {
        return position > 0 && (duration <= 0 || position < duration);
    }

    private static Drawable sharedPoster(Context context, String raw) {
        if (raw == null || Build.VERSION.SDK_INT < 28) return null;
        Uri uri = Uri.parse(raw);
        String scheme = uri.getScheme();
        try {
            if ("https".equals(scheme)) {
                android.graphics.Bitmap bitmap = COVERS.get(raw);
                if (bitmap == null) {
                    byte[] data = HomeWeather.download(raw, 4 * 1024 * 1024);
                    bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(data)), Watching::sizeCover);
                    COVERS.put(raw, bitmap);
                }
                return new android.graphics.drawable.BitmapDrawable(context.getResources(), bitmap);
            }
            if (!ContentResolver.SCHEME_CONTENT.equals(scheme)
                    && !ContentResolver.SCHEME_ANDROID_RESOURCE.equals(scheme)) return null;
            return ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.getContentResolver(), uri), Watching::sizeCover);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    @androidx.annotation.RequiresApi(28)
    private static void sizeCover(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source source) {
        int width = info.getSize().getWidth();
        int height = info.getSize().getHeight();
        float scale = Math.min(1f, 960f / Math.max(width, height));
        decoder.setTargetSize(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
    }
}
