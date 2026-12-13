package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Lightweight schematic of the owner's remote. Only learned spare keys are interactive. */
final class RemoteVisualEditor {
    private static final int LIGHT = 0xffeef3fa, MUTED = 0xffaebdcd, DARK = 0xff141e2b;
    private RemoteVisualEditor() {}

    static void show(Activity a, List<RemoteBinding> bindings, Function<RemoteBinding, String> describe,
                     Consumer<String> select, Runnable list) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.TOP);
        content.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 8));
        content.setBackgroundColor(0xff111720);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout remote = new LinearLayout(a);
        remote.setOrientation(LinearLayout.VERTICAL);
        remote.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 12));
        remote.setBackground(shape(0xff080b10, 0xff526071, dp(a, 22), dp(a, 1)));
        int screenWidth = a.getResources().getConfiguration().screenWidthDp;
        int remoteWidth = Math.max(142, Math.min(196, screenWidth / 3));
        content.addView(remote, new LinearLayout.LayoutParams(dp(a, remoteWidth), -2));
        View top = new RemoteSilhouette(a);
        top.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        remote.addView(top, new LinearLayout.LayoutParams(-1, dp(a, 118)));

        LinearLayout info = new LinearLayout(a);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(a, 16), dp(a, 8), 0, 0);
        content.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView heading = text(a, 22, LIGHT);
        TextView status = text(a, 14, MUTED);
        TextView actions = text(a, 16, LIGHT);
        TextView help = text(a, 13, MUTED);
        info.addView(heading);
        info.addView(status);
        LinearLayout.LayoutParams details = new LinearLayout.LayoutParams(-1, -2);
        details.topMargin = dp(a, 12);
        info.addView(actions, details);
        LinearLayout.LayoutParams note = new LinearLayout.LayoutParams(-1, -2);
        note.topMargin = dp(a, 16);
        info.addView(help, note);
        help.setText(R.string.remote_visual_help);

        AlertDialog dialog = new AlertDialog.Builder(a).setTitle(R.string.remote_edit_title)
                .setView(scroll).setNeutralButton(R.string.remote_visual_list, (d, w) -> list.run())
                .setNegativeButton(android.R.string.cancel, null).create();
        TextView[] buttons = new TextView[RemoteBinding.PHYSICAL.length];
        Consumer<String> detail = name -> {
            heading.setText(name);
            int count = RemoteLayout.count(bindings, name);
            RemoteBinding b = RemoteLayout.unique(bindings, name);
            status.setText(count > 1 ? R.string.remote_visual_multiple : b == null
                    ? R.string.remote_visual_unlearned : R.string.remote_visual_learned);
            actions.setText(count > 1 ? a.getString(R.string.remote_visual_multiple_help) : b == null
                    ? a.getString(R.string.remote_visual_learn_help) : describe.apply(b));
        };
        for (int row = 0; row < 3; row++) {
            LinearLayout pair = new LinearLayout(a);
            pair.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = dp(a, 5);
            remote.addView(pair, rowLp);
            for (int col = 0; col < 2; col++) {
                int i = row * 2 + col;
                String name = RemoteBinding.PHYSICAL[i];
                TextView button = text(a, 12, LIGHT);
                button.setId(View.generateViewId());
                button.setGravity(Gravity.CENTER);
                button.setMinHeight(dp(a, 40));
                button.setPadding(dp(a, 3), dp(a, 4), dp(a, 3), dp(a, 4));
                button.setText(name);
                button.setFocusable(true);
                button.setClickable(true);
                button.setBackground(keyBackground(a));
                button.setTextColor(new ColorStateList(
                        new int[][]{new int[]{android.R.attr.state_focused}, new int[]{}},
                        new int[]{DARK, LIGHT}));
                button.setContentDescription(name + ". " + a.getString(RemoteLayout.count(bindings, name) > 0
                        ? R.string.remote_visual_learned : R.string.remote_visual_unlearned));
                button.setOnFocusChangeListener((v, focused) -> { if (focused) detail.accept(name); });
                button.setOnClickListener(v -> { dialog.dismiss(); select.accept(name); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                if (col == 1) lp.leftMargin = dp(a, 4);
                pair.addView(button, lp);
                buttons[i] = button;
            }
        }
        for (int i = 0; i < buttons.length; i++) {
            if (i % 2 == 0) buttons[i].setNextFocusRightId(buttons[i + 1].getId());
            else buttons[i].setNextFocusLeftId(buttons[i - 1].getId());
            if (i >= 2) buttons[i].setNextFocusUpId(buttons[i - 2].getId());
            if (i < 4) buttons[i].setNextFocusDownId(buttons[i + 2].getId());
        }
        detail.accept(RemoteBinding.PHYSICAL[0]);
        dialog.show();
        buttons[0].requestFocus();
    }

    private static TextView text(Context c, float size, int color) {
        TextView v = new TextView(c);
        v.setTextSize(size); v.setTextColor(color);
        return v;
    }
    private static int dp(Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }
    private static GradientDrawable shape(int color, int border, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); d.setStroke(stroke, border);
        return d;
    }
    private static StateListDrawable keyBackground(Context c) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_focused},
                shape(LIGHT, 0xff93b8e3, dp(c, 12), dp(c, 2)));
        d.addState(new int[]{}, shape(0xff303b4a, 0xff59687c, dp(c, 12), dp(c, 1)));
        return d;
    }

    /** Static vector-like drawing: no bitmap, animation, or background rendering. */
    private static final class RemoteSilhouette extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RemoteSilhouette(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            c.save();
            float scale = Math.min(getWidth() / 120f, getHeight() / 118f);
            c.translate((getWidth() - 120 * scale) / 2f, 0);
            c.scale(scale, scale);
            p.setColor(0xff55606f);
            c.drawCircle(20, 9, 6, p); c.drawCircle(100, 9, 6, p);
            c.drawCircle(60, 12, 8, p);
            p.setColor(0xff414957);
            c.drawCircle(60, 51, 30, p);
            p.setColor(0xff080b10);
            c.drawCircle(60, 51, 13, p);
            p.setColor(0xff9caab9);
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(8);
            c.drawText("OK", 60, 54, p);
            c.drawText("‹", 22, 94, p); c.drawText("HOME", 60, 94, p); c.drawText("TV", 100, 94, p);
            c.drawText("VOL", 22, 108, p); c.drawText("MENU", 60, 108, p); c.drawText("P±", 100, 108, p);
            c.restore();
        }
    }
}
