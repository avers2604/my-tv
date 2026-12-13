package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Device-local editor. Existing TV shortcuts take precedence. No new accessibility permissions. */
final class RemoteEditor {
    private static final String KEY = "remote_editor_bindings_v1";
    private static final int LIMIT = 16;
    private static final String[] TARGETS = {
        TvAction.PICTURE.id, TvAction.SOUND.id, TvAction.TRICOLOR.id, TvAction.QUICK_CONTROL.id,
        TvAction.VOLUME_UP.id, TvAction.VOLUME_DOWN.id, TvAction.MUTE.id,
        "inputs", "screensaver", "rutube_tv", "v2raytun"
    };
    private static final int[] LABELS = {
        R.string.quick_picture, R.string.quick_sound, R.string.tricolor, R.string.remote_edit_quick,
        R.string.av_output_up, R.string.av_output_down, R.string.av_output_mute,
        R.string.inputs, R.string.quick_saver, R.string.remote_edit_rutube, R.string.remote_edit_vpn
    };
    private RemoteEditor() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }
    private static List<RemoteBinding> bindings(Context c) {
        List<RemoteBinding> result = new ArrayList<>();
        Set<String> entries = prefs(c).getStringSet(KEY, Collections.emptySet());
        if (entries == null) return result;
        List<String> sorted = new ArrayList<>(entries);
        Collections.sort(sorted);
        for (String value : sorted) {
            RemoteBinding b = RemoteBinding.decode(value);
            if (b != null && result.size() < LIMIT) result.add(b);
        }
        return result;
    }

    private static boolean reserved(Context c, int key, int scan) {
        SharedPreferences p = prefs(c);
        if (TricolorRemote.matches(p.getInt(TricolorRemote.KEY_CODE, -1),
                p.getInt(TricolorRemote.SCAN_CODE, 0), key, scan)) return true;
        if (SourceRemote.matches(p.getInt(SourceRemote.KEY, -1),
                p.getInt(SourceRemote.SCAN, 0), key, scan)) return true;
        for (int code : c.getResources().getIntArray(R.array.settings_key_scancodes))
            if (scan > 0 && code == scan) return true;
        return false;
    }

    private static boolean conflict(Context c, int key, int scan) {
        if (reserved(c, key, scan) || TclRemote.target(key, scan) != null) return true;
        Config cfg = Config.load(c);
        for (int code : cfg.settingsKeycodes) if (code == key) return true;
        for (int code : cfg.inputKeycodes) if (code == key) return true;
        return RemoteKeys.parseAppKeys(cfg.appKeys).containsKey(key)
                || RemoteKeys.parseHoldAppKeys(cfg.appKeys).containsKey(key)
                || RemoteKeys.parseFrontAppKeys(cfg.appKeys).containsKey(key)
                || RemoteKeys.parseAppScancodes(cfg.appKeys).containsKey(scan)
                || RemoteKeys.parseHoldAppScancodes(cfg.appKeys).containsKey(scan)
                || RemoteKeys.parseFrontAppScancodes(cfg.appKeys).containsKey(scan);
    }

    static boolean handle(Context c, KeyEvent event) {
        int key = event.getKeyCode(), scan = event.getScanCode();
        if (!RemoteBinding.candidate(key) || TclRemote.isDiagnosing()
                || TclRemote.target(key, scan) != null || reserved(c, key, scan)) return false;
        for (RemoteBinding b : bindings(c)) {
            if (b.matches(key, scan)) return RemoteKeys.handle(c, event,
                    RemoteContextTarget.wrap(b.tap, b.homeTap), RemoteContextTarget.wrap(b.hold, b.homeHold),
                    RemoteContextTarget.wrap(b.twice, b.homeTwice));
        }
        return false;
    }

    static void show(Activity a, Runnable changed) {
        RemoteKeys.cancelDoublePresses();
        List<RemoteBinding> current = bindings(a);
        RemoteVisualEditor.show(a, current,
                b -> a.getString(R.string.remote_edit_tap, label(a, b.tap)) + "\n"
                        + a.getString(R.string.remote_edit_double, label(a, b.twice)) + "\n"
                        + a.getString(R.string.remote_edit_hold, label(a, b.hold))
                        + "\n\n" + a.getString(R.string.remote_context_home)
                        + "\n" + a.getString(R.string.remote_edit_tap, contextLabel(a, b.homeTap))
                        + "\n" + a.getString(R.string.remote_edit_double, contextLabel(a, b.homeTwice))
                        + "\n" + a.getString(R.string.remote_edit_hold, contextLabel(a, b.homeHold)),
                physical -> {
                    int count = RemoteLayout.count(current, physical);
                    RemoteBinding b = RemoteLayout.unique(current, physical);
                    if (count > 1) showList(a, changed);
                    else if (b != null) edit(a, changed, b);
                    else capture(a, changed, physical);
                }, () -> showList(a, changed));
    }

    private static void showList(Activity a, Runnable changed) {
        RemoteKeys.cancelDoublePresses();
        List<RemoteBinding> current = bindings(a);
        String[] rows = new String[current.size() + 2];
        rows[0] = a.getString(R.string.remote_edit_add);
        rows[1] = a.getString(R.string.remote_edit_brand);
        for (int i = 0; i < current.size(); i++) {
            RemoteBinding b = current.get(i);
            rows[i + 2] = bindingLabel(b) + " · " + label(a, b.tap)
                    + (b.twice == null ? "" : " / 2×: " + label(a, b.twice))
                    + (b.hold == null ? "" : " / " + label(a, b.hold));
        }
        new AlertDialog.Builder(a).setTitle(R.string.remote_edit_title).setItems(rows, (d, which) -> {
            if (which == 0) capture(a, changed, "");
            else if (which == 1) new AlertDialog.Builder(a).setTitle(R.string.remote_edit_brand)
                    .setItems(RemoteBinding.PHYSICAL, (choice, index) ->
                            capture(a, changed, RemoteBinding.PHYSICAL[index]))
                    .setNegativeButton(android.R.string.cancel, null).show();
            else edit(a, changed, current.get(which - 2));
        }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private static String keyLabel(int key, int scan) {
        return KeyEvent.keyCodeToString(key).replace("KEYCODE_", "") + " (" + scan + ")";
    }
    private static String label(Activity a, String target) {
        if (RemoteAppTarget.reserved(target)) return RemoteApps.label(a, target);
        for (int i = 0; i < TARGETS.length; i++) if (TARGETS[i].equals(target)) return a.getString(LABELS[i]);
        return a.getString(R.string.remote_edit_none);
    }
    private static String contextLabel(Activity a, String target) {
        return target == null ? a.getString(R.string.remote_context_inherit) : label(a, target);
    }
    private static String bindingLabel(RemoteBinding b) {
        return b.physical.isEmpty() ? keyLabel(b.key, b.scan)
                : b.physical + " · " + keyLabel(b.key, b.scan);
    }

    private static void capture(Activity a, Runnable changed, String physical) {
        AlertDialog dialog = new AlertDialog.Builder(a).setTitle(R.string.remote_edit_add)
                .setMessage(physical.isEmpty() ? a.getString(R.string.remote_edit_prompt)
                        : a.getString(R.string.remote_edit_brand_prompt, physical))
                .setNegativeButton(android.R.string.cancel, null)
                .setOnKeyListener((d, key, event) -> {
                    if (!RemoteBinding.eligible(key, event.getScanCode(), physical)) return false;
                    if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                        int scan = event.getScanCode();
                        if (conflict(a, key, scan)) {
                            Toast.makeText(a, R.string.remote_edit_conflict, Toast.LENGTH_LONG).show();
                            return true;
                        }
                        RemoteBinding selected = null;
                        List<RemoteBinding> all = bindings(a);
                        for (RemoteBinding b : all) if (b.matches(key, scan)) selected = b;
                        if (selected == null && all.size() >= LIMIT) {
                            Toast.makeText(a, R.string.remote_edit_limit, Toast.LENGTH_SHORT).show();
                            return true;
                        }
                        d.dismiss();
                        edit(a, changed, selected != null ? selected :
                                new RemoteBinding(key, scan, TvAction.PICTURE.id, null, physical));
                    }
                    return true;
                }).create();
        dialog.show();
        TclRemote.captureKeys(dialog);
    }

    private static void edit(Activity a, Runnable changed, RemoteBinding b) {
        String[] items = {a.getString(R.string.remote_edit_tap, label(a, b.tap)),
                a.getString(R.string.remote_edit_double, label(a, b.twice)),
                a.getString(R.string.remote_edit_hold, label(a, b.hold)),
                a.getString(R.string.remote_context_home),
                a.getString(R.string.remote_edit_save), a.getString(R.string.remote_edit_remove)};
        new AlertDialog.Builder(a).setTitle(bindingLabel(b)).setItems(items, (d, which) -> {
            if (which < 3) choose(a, changed, b, which);
            else if (which == 3) contextMenu(a, changed, b);
            else if (which == 4) {
                if (conflict(a, b.key, b.scan)) {
                    Toast.makeText(a, R.string.remote_edit_conflict, Toast.LENGTH_LONG).show();
                    return;
                }
                save(a, b, false);
                changed.run();
                show(a, changed);
            } else {
                save(a, b, true);
                changed.run();
                show(a, changed);
            }
        }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private static void contextMenu(Activity a, Runnable changed, RemoteBinding b) {
        String[] rows = {
                a.getString(R.string.remote_edit_tap, contextLabel(a, b.homeTap)),
                a.getString(R.string.remote_edit_double, contextLabel(a, b.homeTwice)),
                a.getString(R.string.remote_edit_hold, contextLabel(a, b.homeHold)),
                a.getString(R.string.remote_context_explanation)
        };
        new AlertDialog.Builder(a).setTitle(R.string.remote_context_home).setItems(rows, (d, which) -> {
            if (which == 3) {
                new AlertDialog.Builder(a).setMessage(R.string.remote_context_help)
                        .setPositiveButton(android.R.string.ok, (x, y) -> contextMenu(a, changed, b)).show();
            } else if ((which == 1 && b.twice == null) || (which == 2 && b.hold == null)) {
                Toast.makeText(a, R.string.remote_context_enable_base, Toast.LENGTH_LONG).show();
                edit(a, changed, b);
            } else choose(a, changed, b, which + 3);
        }).setNegativeButton(android.R.string.cancel, (d, w) -> edit(a, changed, b)).show();
    }

    private static void returnToEditor(Activity a, Runnable changed, RemoteBinding b, int gesture) {
        if (gesture >= 3) contextMenu(a, changed, b);
        else edit(a, changed, b);
    }

    private static void choose(Activity a, Runnable changed, RemoteBinding b, int gesture) {
        String[] names = new String[TARGETS.length + 1 + (gesture != 0 ? 1 : 0)];
        for (int i = 0; i < TARGETS.length; i++) names[i] = a.getString(LABELS[i]);
        names[TARGETS.length] = a.getString(R.string.remote_edit_apps);
        if (gesture != 0) names[TARGETS.length + 1] = a.getString(gesture >= 3
                ? R.string.remote_context_inherit : R.string.remote_edit_none);
        int kind = gesture % 3;
        new AlertDialog.Builder(a).setTitle(kind == 0 ? R.string.remote_edit_tap_title
                : kind == 1 ? R.string.remote_edit_double_title : R.string.remote_edit_hold_title)
                .setItems(names, (d, which) -> {
                    if (which == TARGETS.length) {
                        RemoteApps.pick(a, target -> returnToEditor(a, changed, assign(b, gesture, target), gesture),
                                () -> choose(a, changed, b, gesture));
                    } else {
                        String target = which > TARGETS.length ? null : TARGETS[which];
                        returnToEditor(a, changed, assign(b, gesture, target), gesture);
                    }
                }).setNegativeButton(android.R.string.cancel, (d, w) -> returnToEditor(a, changed, b, gesture)).show();
    }

    private static RemoteBinding assign(RemoteBinding b, int gesture, String target) {
        return new RemoteBinding(b.key, b.scan, gesture == 0 ? target : b.tap,
                gesture == 2 ? target : b.hold, b.physical, gesture == 1 ? target : b.twice,
                gesture == 3 ? target : b.homeTap, gesture == 5 ? target : b.homeHold,
                gesture == 4 ? target : b.homeTwice);
    }

    private static void save(Context c, RemoteBinding binding, boolean remove) {
        RemoteKeys.cancelDoublePresses();
        Set<String> next = new HashSet<>();
        for (RemoteBinding b : bindings(c))
            if (!b.matches(binding.key, binding.scan)) next.add(b.encode());
        if (!remove && next.size() < LIMIT) next.add(binding.encode());
        prefs(c).edit().putStringSet(KEY, next).apply();
    }
}
