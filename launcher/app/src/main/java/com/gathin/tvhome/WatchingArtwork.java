package com.gathin.tvhome;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.util.LruCache;

import androidx.annotation.RequiresApi;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Loads visible cover images after the cards have already been bound. One worker bounds decoder memory. */
final class WatchingArtwork {
    static final int BACKDROP_SIZE = 960;
    static final int CARD_SIZE = 480;
    private static final int MAX_DOWNLOAD_BYTES = 4 * 1024 * 1024;
    private static final long RETRY_DELAY_MS = 60_000L;

    private final Context context;
    private final Handler handler;
    private final LruCache<String, Bitmap> images = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) {
            return value.getAllocationByteCount();
        }
    };
    private final LruCache<String, Long> failures = new LruCache<>(32);
    private final java.util.List<Future<?>> requests = new java.util.ArrayList<>(5);
    private ThreadPoolExecutor worker;
    private int generation;

    WatchingArtwork(Context context, Handler handler) {
        this.context = context.getApplicationContext();
        this.handler = handler;
    }

    void display(Watching item, int size, Consumer<Bitmap> onReady) {
        if (Build.VERSION.SDK_INT < 28 || (item.thumbnail == null && item.poster == null)) return;
        String primary = item.thumbnail != null ? item.thumbnail : item.poster;
        String secondary = Objects.equals(primary, item.poster) ? null : item.poster;
        Bitmap cached = images.get(key(primary, size));
        if (cached == null && secondary != null) cached = images.get(key(secondary, size));
        if (cached != null) {
            onReady.accept(cached);
            return;
        }
        if (worker == null) {
            worker = new ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), task ->
                    new Thread(() -> {
                        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                        task.run();
                    }, "tv-cover-art"));
            worker.allowCoreThreadTimeOut(true);
        }
        int request = generation;
        requests.add(worker.submit(() -> {
            Bitmap cover = load(primary, size);
            if (cover == null && secondary != null && !Thread.currentThread().isInterrupted()) {
                cover = load(secondary, size);
            }
            if (cover == null || Thread.currentThread().isInterrupted()) return;
            Bitmap loaded = cover;
            handler.post(() -> {
                if (generation == request) onReady.accept(loaded);
            });
        }));
    }

    void cancel() {
        generation++;
        for (Future<?> request : requests) request.cancel(true);
        requests.clear();
        if (worker != null) worker.purge();
    }

    void clear() {
        cancel();
        images.evictAll();
        failures.evictAll();
    }

    void close() {
        clear();
        if (worker != null) worker.shutdownNow();
    }

    @RequiresApi(28)
    private Bitmap load(String raw, int size) {
        String cacheKey = key(raw, size);
        Bitmap cached = images.get(cacheKey);
        if (cached != null) return cached;
        Long failedAt = failures.get(cacheKey);
        if (failedAt != null && SystemClock.elapsedRealtime() - failedAt < RETRY_DELAY_MS) return null;
        Uri uri = Uri.parse(raw);
        String scheme = uri.getScheme();
        try {
            ImageDecoder.Source source;
            if ("https".equals(scheme)) {
                byte[] data = HomeWeather.download(raw, MAX_DOWNLOAD_BYTES);
                source = ImageDecoder.createSource(ByteBuffer.wrap(data));
            } else if (ContentResolver.SCHEME_CONTENT.equals(scheme)
                    || ContentResolver.SCHEME_ANDROID_RESOURCE.equals(scheme)) {
                source = ImageDecoder.createSource(context.getContentResolver(), uri);
            } else {
                return null;
            }
            if (Thread.currentThread().isInterrupted()) return null;
            Bitmap bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                float scale = Math.min(1f, size / (float) Math.max(width, height));
                decoder.setTargetSize(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
            });
            if (Thread.currentThread().isInterrupted()) return null;
            images.put(cacheKey, bitmap);
            failures.remove(cacheKey);
            return bitmap;
        } catch (IOException | RuntimeException e) {
            if (!Thread.currentThread().isInterrupted()) failures.put(cacheKey, SystemClock.elapsedRealtime());
            return null;
        }
    }

    private static String key(String uri, int size) {
        return size + ":" + uri;
    }
}
