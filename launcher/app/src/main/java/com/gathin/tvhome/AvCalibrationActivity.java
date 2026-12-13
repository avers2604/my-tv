package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Manual, foreground-only tests. No global setting writes or HDMI signal interception. */
public final class AvCalibrationActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable finishTone = this::stopTone;
    private int index = AvTestSignal.GRAY;
    private boolean guide = true;
    private PatternView pattern;
    private TextView hint;
    private AudioTrack track;
    private AudioManager manager;
    private AudioFocusRequest focus;
    private String[] titles, hints;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) index = AvTestSignal.next(state.getInt("pattern", 0), 0);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        manager = getSystemService(AudioManager.class);
        titles = getResources().getStringArray(R.array.av_test_titles);
        hints = getResources().getStringArray(R.array.av_test_hints);
        FrameLayout root = new FrameLayout(this);
        pattern = new PatternView(this);
        root.addView(pattern, new FrameLayout.LayoutParams(-1, -1));
        hint = new TextView(this);
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(15);
        hint.setGravity(Gravity.CENTER);
        hint.setBackgroundColor(0xE0101720);
        int padding = Math.round(12 * getResources().getDisplayMetrics().density);
        hint.setPadding(padding, padding, padding, padding);
        FrameLayout.LayoutParams placement = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(hint, placement);
        setContentView(root);
        updatePattern();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("pattern", index);
        super.onSaveInstanceState(outState);
    }

    private void updatePattern() {
        pattern.invalidate();
        hint.setVisibility(guide || AvTestSignal.isAudio(index) ? View.VISIBLE : View.GONE);
        hint.setText(getString(R.string.av_test_header, index + 1, AvTestSignal.COUNT, titles[index])
                + "\n" + hints[index] + "\n" + getString(AvTestSignal.isAudio(index)
                ? R.string.av_audio_navigation : R.string.av_test_navigation));
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean prev = key == KeyEvent.KEYCODE_DPAD_LEFT;
        boolean next = key == KeyEvent.KEYCODE_DPAD_RIGHT;
        boolean ok = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER
                || key == KeyEvent.KEYCODE_NUMPAD_ENTER;
        if (!prev && !next && !ok) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            if (prev || next) {
                stopTone();
                index = AvTestSignal.next(index, prev ? -1 : 1);
                guide = true;
            } else if (AvTestSignal.isAudio(index)) {
                if (track != null) stopTone();
                else playTone(index == AvTestSignal.RIGHT);
            } else guide = !guide;
            updatePattern();
        }
        return true;
    }

    private void playTone(boolean right) {
        if (manager == null || !hasWindowFocus()) return;
        stopTone();
        AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        try {
            short[] pcm = AvTestSignal.tone(right);
            track = new AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(AvTestSignal.RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.length * 2).build();
            if (track.write(pcm, 0, pcm.length) != pcm.length)
                throw new IllegalStateException("PCM write incomplete");
            AudioFocusRequest request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs).setOnAudioFocusChangeListener(change -> {
                        if (change < 0) stopTone();
                    }, handler).build();
            if (manager.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                throw new IllegalStateException("Audio focus denied");
            focus = request;
            track.play();
            handler.postDelayed(finishTone, 850);
        } catch (RuntimeException failure) {
            stopTone();
            Toast.makeText(this, R.string.av_test_audio_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void stopTone() {
        handler.removeCallbacks(finishTone);
        AudioTrack old = track;
        track = null;
        if (old != null) {
            try { old.stop(); } catch (IllegalStateException ignored) { }
            old.release();
        }
        AudioFocusRequest oldFocus = focus;
        focus = null;
        if (manager != null && oldFocus != null) manager.abandonAudioFocusRequest(oldFocus);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) stopTone();
    }

    @Override protected void onPause() {
        stopTone();
        super.onPause();
    }

    private final class PatternView extends View {
        private final Paint paint = new Paint();
        private final int[] gray = AvTestSignal.grayscale(11);
        private final int[] nearBlack = {0, 4, 8, 12, 16, 24, 32};
        private final int[] nearWhite = {220, 228, 235, 240, 246, 251, 255};
        private final int[] colors = {Color.WHITE, Color.YELLOW, Color.CYAN, Color.GREEN,
                Color.MAGENTA, Color.RED, Color.BLUE, Color.BLACK};

        PatternView(Context context) { super(context); }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            switch (index) {
                case AvTestSignal.GRAY: strips(canvas, gray, true); break;
                case AvTestSignal.BLACK_LEVEL: strips(canvas, nearBlack, true); break;
                case AvTestSignal.WHITE_LEVEL: strips(canvas, nearWhite, true); break;
                case AvTestSignal.COLORS: strips(canvas, colors, false); break;
                case AvTestSignal.OVERSCAN: boundaries(canvas); break;
                case AvTestSignal.RED: canvas.drawColor(Color.RED); break;
                case AvTestSignal.GREEN: canvas.drawColor(Color.GREEN); break;
                case AvTestSignal.BLUE: canvas.drawColor(Color.BLUE); break;
                case AvTestSignal.WHITE: canvas.drawColor(Color.WHITE); break;
                case AvTestSignal.BLACK: canvas.drawColor(Color.BLACK); break;
                default: canvas.drawColor(0xFF101720); break;
            }
        }

        private void strips(Canvas canvas, int[] values, boolean grayscale) {
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < values.length; i++) {
                int value = values[i];
                paint.setColor(grayscale ? Color.rgb(value, value, value) : value);
                canvas.drawRect((int) ((long) i * getWidth() / values.length), 0,
                        (int) ((long) (i + 1) * getWidth() / values.length), getHeight(), paint);
            }
        }

        private void boundaries(Canvas canvas) {
            canvas.drawColor(Color.BLACK);
            float w = getWidth(), h = getHeight();
            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2f, h / 360f));
            float edge = paint.getStrokeWidth() / 2f;
            canvas.drawRect(edge, edge, w - edge, h - edge, paint);
            for (float inset : new float[]{.05f, .10f})
                canvas.drawRect(w * inset, h * inset, w * (1 - inset), h * (1 - inset), paint);
            canvas.drawLine(w / 2, 0, w / 2, h, paint);
            canvas.drawLine(0, h / 2, w, h / 2, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }
}
