package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.media.tv.TvContract.PreviewPrograms;
import android.media.tv.TvContract.WatchNextPrograms;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** Displays the focused app's published preview alongside the user's Watch Next entry. */
final class WatchingStrip {
    private static final int MAX_HOME_CARDS = 4;
    private static final long FOCUS_SETTLE_MS = 160;
    private static final List<Watching> NO_PREVIEWS = Collections.emptyList();

    private final Activity home;
    private final Context app;
    private final LinearLayout content;
    private final LinearLayout row;
    private final View featured;
    private final TextView heading;
    private final ImageView backdrop;
    private final Runnable focusUp;
    private final Runnable focusDown;
    private final Consumer<Boolean> previewVisibility;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LruCache<String, List<Watching>> previewCache = new LruCache<>(12);
    private final ArrayList<View> cards = new ArrayList<>(MAX_HOME_CARDS);
    private final WatchingArtwork artwork;
    private final Runnable providerRefresh = this::load;
    private final ContentObserver sharedObserver = new ContentObserver(handler) {
        @Override public void onChange(boolean selfChange) {
            if (!active || !sharedEnabled) return;
            sharedDirty = true;
            reschedule(350);
        }
    };
    private final ContentObserver previewObserver = new ContentObserver(handler) {
        @Override public void onChange(boolean selfChange) {
            if (!active || !previewsEnabled) return;
            previewCache.evictAll();
            reschedule(350);
        }
    };
    private boolean observingShared;
    private boolean observingPreviews;
    private boolean active;
    private boolean compact;
    private boolean spaceAvailable = true;
    private boolean sharedEnabled;
    private boolean previewsEnabled;
    private boolean sharedDirty;
    private String focusedPackage;
    private Watching watching;
    private Watching shownWatching;
    private List<Watching> shownPreviews;
    private ExecutorService worker;
    private Future<?> pending;
    private CancellationSignal query;

    WatchingStrip(Activity home, Runnable focusUp, Runnable focusDown, Consumer<Boolean> previewVisibility) {
        this.home = home;
        app = home.getApplicationContext();
        this.focusUp = focusUp;
        this.focusDown = focusDown;
        this.previewVisibility = previewVisibility;
        content = home.findViewById(R.id.watchingContent);
        row = home.findViewById(R.id.watchingStrip);
        featured = home.findViewById(R.id.watchingFeatured);
        heading = home.findViewById(R.id.watchingHeading);
        backdrop = home.findViewById(R.id.featuredBackdrop);
        artwork = new WatchingArtwork(app, handler);
        featured.setOnClickListener(v -> open((Watching) v.getTag()));
        featured.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                focusUp.run();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (!focusPreview()) focusDown.run();
                return true;
            }
            return false;
        });
    }

    void setCompact(boolean compact) {
        if (this.compact == compact) return;
        this.compact = compact;
        content.setOrientation(compact ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        content.setGravity(compact ? android.view.Gravity.CENTER_VERTICAL : android.view.Gravity.TOP);
        LinearLayout.LayoutParams hero = (LinearLayout.LayoutParams) featured.getLayoutParams();
        hero.width = compact ? 0 : LinearLayout.LayoutParams.WRAP_CONTENT;
        hero.weight = compact ? 1f : 0f;
        hero.topMargin = dp(compact ? 0 : 14);
        featured.setLayoutParams(hero);
        LinearLayout.LayoutParams previews = (LinearLayout.LayoutParams) row.getLayoutParams();
        previews.width = compact ? 0 : LinearLayout.LayoutParams.MATCH_PARENT;
        previews.weight = compact ? 1.65f : 0f;
        row.setLayoutParams(previews);
        featured.<TextView>findViewById(R.id.watchingHeadline).setTextSize(compact ? 24 : 40);
        ProgressBar progress = featured.findViewById(R.id.watchingFeaturedProgress);
        progress.getLayoutParams().width = dp(compact ? 54 : 176);
        progress.requestLayout();
        for (View card : cards) {
            card.getLayoutParams().height = dp(compact ? 74 : 98);
            card.requestLayout();
        }
        List<Watching> current = shownPreviews;
        shownPreviews = null;
        bind(current != null ? current : NO_PREVIEWS);
    }

    void setSpaceAvailable(boolean available) {
        if (spaceAvailable == available) return;
        spaceAvailable = available;
        List<Watching> current = shownPreviews;
        shownPreviews = null;
        bind(current != null ? current : NO_PREVIEWS);
    }

    private int dp(int value) {
        return Math.round(value * home.getResources().getDisplayMetrics().density);
    }

    void refresh() {
        active = true;
        sharedEnabled = Watching.sharedEnabled(home);
        previewsEnabled = Watching.enabled(home, Watching.SHOW_PREVIEWS);
        sharedDirty = sharedEnabled;
        if (!sharedEnabled) watching = null;
        // The provider may have changed while Home was in the background.
        previewCache.evictAll();
        observe();
        if (!previewsEnabled) bind(NO_PREVIEWS);
        load();
    }

    void focusApp(String packageName) {
        if (Objects.equals(packageName, focusedPackage)) return;
        focusedPackage = packageName;
        if (!active || !previewsEnabled) return;
        List<Watching> cached = packageName == null ? NO_PREVIEWS : previewCache.get(packageName);
        bind(cached != null ? cached : NO_PREVIEWS);
        reschedule(cached == null ? FOCUS_SETTLE_MS : 0);
    }

    private void reschedule(long delay) {
        cancelLoad();
        handler.removeCallbacks(providerRefresh);
        handler.postDelayed(providerRefresh, delay);
    }

    private void load() {
        if (!active) return;
        cancelLoad();
        String selection = previewsEnabled ? focusedPackage : null;
        List<Watching> cached = selection == null ? NO_PREVIEWS : previewCache.get(selection);
        boolean loadShared = sharedDirty;
        if (!loadShared && cached != null) {
            bind(cached);
            return;
        }
        if (worker == null) worker = Executors.newSingleThreadExecutor();
        CancellationSignal request = new CancellationSignal();
        query = request;
        pending = worker.submit(() -> {
            Watching resume = loadShared ? Watching.loadShared(app, request) : null;
            if (request.isCanceled()) return;
            List<Watching> previews = cached != null ? cached : Watching.loadPreviews(app, selection, request);
            if (request.isCanceled()) return;
            handler.post(() -> {
                if (query != request || !active) return;
                pending = null;
                query = null;
                if (loadShared) {
                    watching = resume;
                    sharedDirty = false;
                }
                if (cached == null) previewCache.put(selection, previews);
                bind(previews);
            });
        });
    }

    private boolean focusPreview() {
        return row.getVisibility() == View.VISIBLE && !cards.isEmpty() && cards.get(0).requestFocus();
    }

    boolean focusFirst() {
        if (!spaceAvailable) return false;
        if (focusPreview()) return true;
        return featured.getVisibility() == View.VISIBLE && featured.requestFocus();
    }

    void pause() {
        active = false;
        observe();
        handler.removeCallbacks(providerRefresh);
        cancelLoad();
        artwork.cancel();
    }

    void trimMemory() {
        artwork.clear();
        previewCache.evictAll();
        watching = null;
        bind(NO_PREVIEWS);
    }

    private void cancelLoad() {
        if (query != null) query.cancel();
        if (pending != null) pending.cancel(true);
        query = null;
        pending = null;
    }

    private void observe() {
        observingShared = observe(active && sharedEnabled, observingShared, WatchNextPrograms.CONTENT_URI, sharedObserver);
        observingPreviews = observe(active && previewsEnabled, observingPreviews, PreviewPrograms.CONTENT_URI, previewObserver);
    }

    private boolean observe(boolean wanted, boolean registered, android.net.Uri uri, ContentObserver observer) {
        if (wanted == registered) return registered;
        if (!wanted) {
            home.getContentResolver().unregisterContentObserver(observer);
            return false;
        }
        try {
            home.getContentResolver().registerContentObserver(uri, true, observer);
            return true;
        } catch (RuntimeException ignored) {
            return false; // Some TV providers only support explicit reads on resume.
        }
    }

    void close() {
        pause();
        artwork.close();
        if (worker != null) worker.shutdownNow();
    }

    private void bind(List<Watching> previews) {
        if (watching == shownWatching && previews == shownPreviews) return;
        shownWatching = watching;
        shownPreviews = previews;
        artwork.cancel();
        Intent focused = targetOf(home.getCurrentFocus());
        if (!spaceAvailable) {
            content.setVisibility(View.GONE);
            if (backdrop != null) {
                backdrop.setVisibility(View.GONE);
                backdrop.setImageDrawable(null);
            }
            featured.setTag(null);
            previewVisibility.accept(false);
            if (focused != null) focusDown.run();
            return;
        }
        content.setVisibility(View.VISIBLE);
        Watching highlight = watching != null ? watching : previews.isEmpty() ? null : previews.get(0);
        bindFeatured(highlight);
        previewVisibility.accept(highlight != null);
        View focusTarget = highlight != null && highlight.target.filterEquals(focused) ? featured : null;
        int count = 0;
        for (Watching item : previews) {
            if (highlight != null && highlight.target.filterEquals(item.target)) continue;
            if (count == (compact ? 2 : MAX_HOME_CARDS)) break;
            View card = bindCard(count++, item);
            if (item.target.filterEquals(focused)) focusTarget = card;
        }
        for (int i = count; i < cards.size(); i++) {
            View card = cards.get(i);
            card.setTag(null);
            card.<ImageView>findViewById(R.id.watchingArt).setImageDrawable(null);
            card.setVisibility(View.GONE);
        }
        row.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        heading.setVisibility(compact ? View.GONE : row.getVisibility());
        if (count != 0) heading.setText(home.getString(R.string.preview_heading, previews.get(0).source));
        if (focusTarget != null) focusTarget.requestFocus();
        else if (focused != null && !focusFirst()) focusDown.run();
    }

    private static Intent targetOf(View view) {
        if (view == null || !(view.getTag() instanceof Watching)) return null;
        return ((Watching) view.getTag()).target;
    }

    private void bindFeatured(Watching item) {
        boolean sameItem = featured.getTag() == item;
        featured.setVisibility(item == null ? View.GONE : View.VISIBLE);
        featured.setTag(item);
        if (backdrop != null) {
            if (!sameItem) {
                backdrop.setImageDrawable(null);
                backdrop.setVisibility(View.GONE);
            }
            if (item != null && backdrop.getVisibility() != View.VISIBLE) {
                artwork.display(item, WatchingArtwork.BACKDROP_SIZE, image -> {
                    backdrop.setImageBitmap(image);
                    backdrop.setVisibility(View.VISIBLE);
                });
            }
        }
        if (item == null || sameItem) return;
        boolean resume = item == watching;
        ((TextView) featured.findViewById(R.id.watchingKicker))
                .setText(home.getString(resume ? R.string.watch_source : R.string.preview_source, item.source));
        ((TextView) featured.findViewById(R.id.watchingHeadline)).setText(item.title);
        View timeline = featured.findViewById(R.id.watchingTimeline);
        timeline.setVisibility(resume && item.duration > 0 ? View.VISIBLE : View.GONE);
        if (timeline.getVisibility() == View.VISIBLE) {
            ((ProgressBar) timeline.findViewById(R.id.watchingFeaturedProgress))
                    .setProgress(Watching.percent(item.position, item.duration));
            long minutes = Math.max(1, (item.duration - item.position + 59_999) / 60_000);
            ((TextView) timeline.findViewById(R.id.watchingRemaining))
                    .setText(home.getString(R.string.watch_remaining, minutes));
        }
    }

    private View bindCard(int index, Watching item) {
        View card = index < cards.size() ? cards.get(index) : addCard();
        card.setTag(item);
        card.setVisibility(View.VISIBLE);
        ((TextView) card.findViewById(R.id.watchingTitle)).setText(item.title);
        ImageView art = card.findViewById(R.id.watchingArt);
        int pad = Math.round(14 * home.getResources().getDisplayMetrics().density);
        art.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        art.setPadding(pad, pad, pad, pad);
        art.setImageDrawable(item.icon == null ? null : item.icon.newDrawable(home.getResources()));
        artwork.display(item, WatchingArtwork.CARD_SIZE, image -> showCover(art, image));
        card.setContentDescription(home.getString(R.string.preview_accessible, item.title, item.source));
        return card;
    }

    private static void showCover(ImageView image, Bitmap bitmap) {
        image.setPadding(0, 0, 0, 0);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageBitmap(bitmap);
    }

    private View addCard() {
        View card = home.getLayoutInflater().inflate(R.layout.watching_card, row, false);
        if (compact) card.getLayoutParams().height = dp(74);
        card.setOnClickListener(v -> open((Watching) v.getTag()));
        card.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                if (!featured.requestFocus()) focusUp.run();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                focusDown.run();
                return true;
            }
            return false;
        });
        row.addView(card);
        cards.add(card);
        return card;
    }

    private void open(Watching item) {
        if (item == null) return;
        try {
            home.startActivity(item.target);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(home, R.string.video_unavailable, Toast.LENGTH_SHORT).show();
            refresh();
        }
    }
}
