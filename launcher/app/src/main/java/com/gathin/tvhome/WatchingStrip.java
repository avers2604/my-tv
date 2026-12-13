package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.ContentObserver;
import android.media.tv.TvContract.PreviewPrograms;
import android.media.tv.TvContract.WatchNextPrograms;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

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
    private final Activity home;
    private final LinearLayout row;
    private final View featured;
    private final TextView heading;
    private final ImageView backdrop;
    private final Runnable focusUp;
    private final Runnable focusDown;
    private final Consumer<Boolean> previewVisibility;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable providerRefresh = this::load;
    private final ContentObserver observer = new ContentObserver(handler) {
        @Override public void onChange(boolean selfChange) {
            if (!observing) return;
            handler.removeCallbacks(providerRefresh);
            handler.postDelayed(providerRefresh, 350);
        }
    };
    private boolean observing;
    private boolean active;
    private boolean previewVisible;
    private String focusedPackage;
    private List<Watching> watching = Collections.emptyList();
    private ExecutorService worker;
    private Future<?> pending;
    private int generation;

    WatchingStrip(Activity home, Runnable focusUp, Runnable focusDown, Consumer<Boolean> previewVisibility) {
        this.home = home;
        this.focusUp = focusUp;
        this.focusDown = focusDown;
        this.previewVisibility = previewVisibility;
        row = home.findViewById(R.id.watchingStrip);
        featured = home.findViewById(R.id.watchingFeatured);
        heading = home.findViewById(R.id.watchingHeading);
        backdrop = home.findViewById(R.id.featuredBackdrop);
    }

    void refresh() {
        active = true;
        load();
    }

    void focusApp(String packageName) {
        if (Objects.equals(packageName, focusedPackage)) return;
        focusedPackage = packageName;
        if (!active || !Watching.enabled(home, Watching.SHOW_PREVIEWS)) return;
        cancelLoad();
        if (previewVisible) bind(Collections.emptyList());
        handler.removeCallbacks(providerRefresh);
        handler.postDelayed(providerRefresh, 200);
    }

    private void load() {
        if (!active) return;
        cancelLoad();
        boolean shared = Watching.sharedEnabled(home);
        boolean previews = Watching.enabled(home, Watching.SHOW_PREVIEWS);
        observe(shared, previews);
        if (!shared && !previews) {
            watching = Collections.emptyList();
            bind(Collections.emptyList());
            return;
        }
        if (worker == null) worker = Executors.newSingleThreadExecutor();
        int request = generation;
        String selection = focusedPackage;
        pending = worker.submit(() -> {
            List<Watching> items = shared ? Watching.load(home.getApplicationContext()) : Collections.emptyList();
            List<Watching> preview = previews ? Watching.loadPreviews(home.getApplicationContext(), selection)
                    : Collections.emptyList();
            home.runOnUiThread(() -> {
                if (request != generation || home.isDestroyed()) return;
                watching = items;
                bind(preview);
            });
        });
    }

    boolean focusFirst() {
        if (row.getChildCount() != 0) return row.getChildAt(0).requestFocus();
        return featured.getVisibility() == View.VISIBLE && featured.requestFocus();
    }

    void pause() {
        active = false;
        observe(false, false);
        handler.removeCallbacks(providerRefresh);
        cancelLoad();
    }

    private void cancelLoad() {
        generation++;
        if (pending != null) pending.cancel(true);
        pending = null;
    }

    private void observe(boolean shared, boolean previews) {
        boolean target = shared || previews;
        if (target == observing) return;
        if (target) {
            try {
                if (shared) home.getContentResolver().registerContentObserver(WatchNextPrograms.CONTENT_URI, true, observer);
                if (previews) home.getContentResolver().registerContentObserver(PreviewPrograms.CONTENT_URI, true, observer);
                observing = true;
            } catch (RuntimeException ignored) {
                home.getContentResolver().unregisterContentObserver(observer);
                // Refresh on return to Home if the TV provider doesn't support observers.
            }
        } else {
            observing = false;
            home.getContentResolver().unregisterContentObserver(observer);
        }
    }

    void close() {
        pause();
        if (worker != null) worker.shutdownNow();
    }

    private void bind(List<Watching> previews) {
        Intent focused = featured.hasFocus() ? (Intent) featured.getTag() : null;
        for (int i = 0; i < row.getChildCount(); i++) {
            View card = row.getChildAt(i);
            if (card.hasFocus()) focused = (Intent) card.getTag();
        }
        Watching resume = watching.isEmpty() ? null : watching.get(0);
        Watching highlight = resume != null ? resume : previews.isEmpty() ? null : previews.get(0);
        previewVisible = !previews.isEmpty();
        bindFeatured(highlight, resume != null);
        previewVisibility.accept(highlight != null);
        row.removeAllViews();
        View focusTarget = highlight != null && highlight.target.filterEquals(focused) ? featured : null;
        int cards = 0;
        for (Watching item : previews) {
            if (highlight != null && highlight.target.filterEquals(item.target)) continue;
            if (cards++ == MAX_HOME_CARDS) break;
            View card = add(item);
            if (item.target.filterEquals(focused)) focusTarget = card;
        }
        row.setVisibility(row.getChildCount() == 0 ? View.GONE : View.VISIBLE);
        heading.setVisibility(row.getVisibility());
        if (!previews.isEmpty()) heading.setText(home.getString(R.string.preview_heading, previews.get(0).source));
        if (focusTarget != null) focusTarget.requestFocus();
        else if (focused != null && !focusFirst()) focusDown.run();
    }

    private void bindFeatured(Watching item, boolean resume) {
        featured.setVisibility(item == null ? View.GONE : View.VISIBLE);
        featured.setTag(item == null ? null : item.target);
        if (backdrop != null) {
            backdrop.setImageDrawable(item == null ? null : item.cover);
            backdrop.setVisibility(item == null || item.cover == null ? View.GONE : View.VISIBLE);
        }
        if (item == null) return;
        TextView kicker = featured.findViewById(R.id.watchingKicker);
        kicker.setText(home.getString(resume ? R.string.watch_source : R.string.preview_source, item.source));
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
        featured.setOnClickListener(v -> open(item));
        featured.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                focusUp.run();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (row.getChildCount() == 0 || !row.getChildAt(0).requestFocus()) focusDown.run();
                return true;
            }
            return false;
        });
    }

    private View add(Watching item) {
        View card = home.getLayoutInflater().inflate(R.layout.watching_card, row, false);
        card.setTag(item.target);
        ((TextView) card.findViewById(R.id.watchingTitle)).setText(item.title);
        ImageView art = card.findViewById(R.id.watchingArt);
        art.setImageDrawable(item.art);
        if (item.cover == null) {
            art.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int pad = Math.round(14 * home.getResources().getDisplayMetrics().density);
            art.setPadding(pad, pad, pad, pad);
        }
        card.setContentDescription(home.getString(R.string.preview_accessible, item.title, item.source));
        card.setOnClickListener(v -> open(item));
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
        return card;
    }

    private void open(Watching item) {
        try {
            home.startActivity(item.target);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(home, R.string.video_unavailable, Toast.LENGTH_SHORT).show();
            refresh();
        }
    }
}
