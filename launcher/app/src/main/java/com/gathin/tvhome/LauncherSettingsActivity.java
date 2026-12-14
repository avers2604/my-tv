package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.tv.TvInputInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends Activity {
    private ConnectTvProbe connectProbe;

    private void showConnectService() {
        boolean active=ConnectService.active();
        AlertDialog.Builder menu=new AlertDialog.Builder(this).setTitle(R.string.connect_service_title);
        if(active){
            menu.setMessage(ConnectService.ready()?R.string.connect_service_running:R.string.connect_service_starting)
                .setPositiveButton(R.string.connect_service_stop,(d,w)->ConnectService.stop(this));
        }else if(new ConnectTrustedPhones(this).list().isEmpty()){
            menu.setMessage(R.string.connect_service_no_phones).setPositiveButton(android.R.string.ok,null);
        }else{
            android.widget.CheckBox apps=new android.widget.CheckBox(this);
            apps.setText(R.string.connect_service_allow_apps);
            apps.setChecked(false);
            android.widget.CheckBox tricolor=new android.widget.CheckBox(this);
            tricolor.setText(R.string.connect_service_allow_tricolor);tricolor.setChecked(false);
            android.widget.LinearLayout scopes=new android.widget.LinearLayout(this);
            scopes.setOrientation(android.widget.LinearLayout.VERTICAL);scopes.addView(apps);scopes.addView(tricolor);
            menu.setMessage(R.string.connect_service_confirm).setView(scopes).setPositiveButton(R.string.connect_service_start,(d,w)->{
                if(connectProbe!=null){connectProbe.close();connectProbe=null;}
                try{startForegroundService(new Intent(this,ConnectService.class).putExtra(ConnectService.EXTRA_APPS,apps.isChecked())
                    .putExtra(ConnectService.EXTRA_TRICOLOR,tricolor.isChecked()));}
                catch(RuntimeException failure){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();}
            });
        }
        menu.setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showTrustedPhones() {
        ConnectTrustedPhones phones=new ConnectTrustedPhones(this);
        java.util.List<String> records=phones.list();
        if(records.isEmpty()){
            new AlertDialog.Builder(this).setTitle(R.string.connect_trust_title).setMessage(R.string.connect_trust_empty)
                .setPositiveButton(android.R.string.ok,null).show();return;
        }
        String[] rows=new String[records.size()];
        for(int i=0;i<rows.length;i++)rows[i]=getString(R.string.connect_trust_id,records.get(i).substring(0,12));
        new AlertDialog.Builder(this).setTitle(R.string.connect_trust_title).setItems(rows,(d,w)->
            new AlertDialog.Builder(this).setMessage(R.string.connect_trust_revoke)
                .setPositiveButton(android.R.string.ok,(x,y)->{
                    if(!phones.revoke(records.get(w)))Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();
                    showTrustedPhones();
                }).setNegativeButton(android.R.string.cancel,null).show())
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    @Override protected void onStop() {
        if (connectProbe != null) { connectProbe.close(); connectProbe = null; }
        super.onStop();
    }
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    private SharedPreferences choices;
    private final TextView[] columnChoices = new TextView[4];
    private final TextView[] rowChoices = new TextView[4];
    private static final int[] DOCK_OPACITIES = {100, 70, 50, 30};
    private final TextView[] dockChoices = new TextView[DOCK_OPACITIES.length];
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};
    private final TextView[] clockChoices = new TextView[CLOCK_FORMATS.length];
    private TextView wallpaperChoice;
    private TextView animationsChoice;
    private TextView advancedChoice;
    private TextView followThemeChoice;
    private TextView tricolorInputChoice;
    private TextView tricolorCecChoice;
    private TextView tricolorRemoteChoice;
    private TextView hdmiStartChoice;
    private boolean hdmiStartAllowed;
    private TextView openOnStartChoice;
    private List<String> inputSources;
    private int columns;
    private int rowsBelowDock;
    private int dockOpacity;
    private String clockFormat;
    private boolean animations;
    private boolean advancedEffects;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        inputSources = config.inputSources;
        findViewById(R.id.homeDesignChoice).setOnClickListener(v -> {
            String[] ids = {HomeDesign.CLASSIC, HomeDesign.AMBIENT};
            CharSequence[] labels = {getString(R.string.home_design_classic), getString(R.string.home_design_ambient)};
            int selected = HomeDesign.AMBIENT.equals(choices.getString(HomeDesign.KEY, HomeDesign.CLASSIC)) ? 1 : 0;
            new AlertDialog.Builder(this).setTitle(R.string.home_design_title)
                    .setSingleChoiceItems(labels, selected, (dialog, index) -> {
                        choices.edit().putString(HomeDesign.KEY, ids[index]).apply();
                        changed();
                        reloadLocalChoices();
                        refresh();
                        dialog.dismiss();
                    }).setNegativeButton(android.R.string.cancel, null).show();
        });
        findViewById(R.id.ambientTricolorChoice).setOnClickListener(v -> {
            boolean enabled = choices.getBoolean(HomeDesign.TRICOLOR_SHORTCUT, HomeDesign.DEFAULT_TRICOLOR_SHORTCUT);
            choices.edit().putBoolean(HomeDesign.TRICOLOR_SHORTCUT, !enabled).apply();
            changed();
            refresh();
        });
        findViewById(R.id.performanceModeChoice).setOnClickListener(v -> {
            String[] ids = {PerformancePolicy.AUTO, PerformancePolicy.LITE, PerformancePolicy.NORMAL};
            CharSequence[] labels = {getString(R.string.performance_auto), getString(R.string.performance_lite),
                    getString(R.string.performance_normal)};
            String current = PerformanceMode.selection(this);
            int selected = PerformancePolicy.LITE.equals(current) ? 1 : PerformancePolicy.NORMAL.equals(current) ? 2 : 0;
            new AlertDialog.Builder(this).setTitle(R.string.performance_mode_title)
                    .setSingleChoiceItems(labels, selected, (dialog, index) -> {
                        choices.edit().putString(PerformanceMode.KEY, ids[index]).apply();
                        changed();
                        reloadLocalChoices();
                        refresh();
                        dialog.dismiss();
                    }).setNegativeButton(android.R.string.cancel, null).show();
        });
        View reorderChoice = findViewById(R.id.reorderChoice);
        reorderChoice.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        rowsBelowDock = config.rowsBelowDock;
        dockOpacity = config.dockOpacity;
        clockFormat = config.clockFormat;
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;

        int[] ids = {R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + 4;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] rowIds = {R.id.rows0, R.id.rows1, R.id.rows2, R.id.rows3};
        for (int i = 0; i < rowIds.length; i++) {
            final int value = i;
            rowChoices[i] = findViewById(rowIds[i]);
            rowChoices[i].setOnClickListener(v -> {
                if (rowsBelowDock == value) return;
                rowsBelowDock = value;
                choices.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] dockIds = {R.id.dock100, R.id.dock70, R.id.dock50, R.id.dock30};
        for (int i = 0; i < dockIds.length; i++) {
            final int value = DOCK_OPACITIES[i];
            dockChoices[i] = findViewById(dockIds[i]);
            dockChoices[i].setOnClickListener(v -> {
                if (dockOpacity == value) return;
                dockOpacity = value;
                choices.edit().putInt(Config.DOCK_OPACITY_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] clockIds = {R.id.clockSystem, R.id.clock12, R.id.clock24};
        for (int i = 0; i < clockIds.length; i++) {
            final String value = CLOCK_FORMATS[i];
            clockChoices[i] = findViewById(clockIds[i]);
            clockChoices[i].setOnClickListener(v -> {
                if (value.equals(clockFormat)) return;
                clockFormat = value;
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, value).apply();
                changed();
                refresh();
            });
        }
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(rowChoices);
            reverseRow(dockChoices);
            reverseRow(clockChoices);
        }
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> showWallpaperPicker());
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            choices.edit().putBoolean("animations", animations)
                    .putBoolean("advanced_effects", advancedEffects).apply();
            changed();
            refresh();
        });
        advancedChoice = findViewById(R.id.advancedChoice);
        advancedChoice.setOnClickListener(v -> {
            if (advancedEffects) {
                setAdvanced(false);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.advanced_effects)
                        .setMessage(R.string.advanced_effects_warning)
                        .setPositiveButton(R.string.enable, (dialog, which) -> setAdvanced(true))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        tricolorInputChoice = findViewById(R.id.tricolorInputChoice);
        tricolorInputChoice.setOnClickListener(v -> showTricolorInputPicker());
        tricolorCecChoice = findViewById(R.id.tricolorCecChoice);
        tricolorCecChoice.setOnClickListener(v -> showTricolorCecPicker());
        tricolorRemoteChoice = findViewById(R.id.tricolorRemoteChoice);
        tricolorRemoteChoice.setOnClickListener(v -> showTricolorRemotePicker());
        hdmiStartAllowed = config.openOnStartChoice && !config.bootToLiveTv;
        hdmiStartChoice = findViewById(R.id.hdmiStartChoice);
        hdmiStartChoice.setOnClickListener(v -> showHdmiStartPicker());
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        if (config.openOnStartChoice) {
            openOnStartChoice.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
                    .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY)
                    .remove(OpenOnStart.KEY).remove(OpenOnStart.HDMI_ON_WAKE_KEY).remove(TvProfile.KEY).commit();
            Config current = Config.load(this);
            columns = current.columns;
            rowsBelowDock = current.rowsBelowDock;
            dockOpacity = current.dockOpacity;
            clockFormat = current.clockFormat;
            animations = current.animations;
            advancedEffects = current.animations && current.advancedEffects;
            changed();
            refresh();
        });
        findViewById(R.id.tvProfileChoice).setOnClickListener(v -> showTvProfiles());
        findViewById(R.id.backupChoice).setOnClickListener(v -> showBackupOptions());
        findViewById(R.id.updateSourceChoice).setOnClickListener(v -> TvUpdates.editFolder(this, this::refresh));
        findViewById(R.id.updateChoice).setOnClickListener(v -> {
            if (TvUpdates.configured(this)) TvUpdates.check(this);
            else TvUpdates.editFolder(this, this::refresh);
        });
        findViewById(R.id.sourceRemoteChoice).setOnClickListener(v -> showSourceRemotePicker());
        findViewById(R.id.remoteHelperChoice).setOnClickListener(v -> showRemoteHelper());
        findViewById(R.id.remoteEditorChoice).setOnClickListener(v -> RemoteEditor.show(this, this::changed));
        findViewById(R.id.connectServiceChoice).setOnClickListener(v -> showConnectService());
        findViewById(R.id.connectTrustedChoice).setOnClickListener(v -> {
            ConnectService.stop(this);
            if (connectProbe != null) { connectProbe.close(); connectProbe = null; }
            showTrustedPhones();
        });
        findViewById(R.id.connectProbeChoice).setOnClickListener(v -> {
            ConnectService.stop(this);
            if (connectProbe != null) connectProbe.close();
            connectProbe = ConnectTvProbe.show(this);
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v ->
                open(new Intent(this, HomeSettingsActivity.class)));
        findViewById(R.id.tvSettingsChoice).setOnClickListener(v ->
                open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        refresh();
        if (config.launcherSettingsButton) reorderChoice.requestFocus();
        else columnChoices[Math.max(0, Math.min(columns - 4, 3))].requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTricolorControls();
        refreshRemoteControls();
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new java.util.ArrayList<>(WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        String[] labels = new String[images.size() + 1];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.wallpaper_none);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : indexOf(images, current);
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == images.size()) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY,
                                images.get(which).getName()).apply();
                    }
                    changed();
                    Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showTricolorInputPicker() {
        List<TvInputInfo> ports = TricolorInput.ports(this, inputSources);
        String current = tricolorInputId();
        String[] labels = new String[ports.size() + 1];
        labels[0] = getString(R.string.off);
        int checked = current.isEmpty() ? 0 : -1;
        for (int i = 0; i < ports.size(); i++) {
            TvInputInfo port = ports.get(i);
            labels[i + 1] = TricolorInput.label(this, port);
            if (port.getId().equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.tricolor_input)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    String selected = which == 0 ? "" : ports.get(which - 1).getId();
                    if (selected.equals(current)) return;
                    SharedPreferences.Editor edit = choices.edit().remove(TricolorInput.CEC_KEY);
                    if (selected.isEmpty()) {
                        edit.remove(TricolorInput.KEY);
                        edit.remove(OpenOnStart.HDMI_ON_WAKE_KEY);
                        if (TricolorInput.START_TARGET.equals(choices.getString(OpenOnStart.KEY, "")))
                            edit.remove(OpenOnStart.KEY);
                    } else {
                        edit.putString(TricolorInput.KEY, selected);
                        if (hdmiStartAllowed && TvProfile.index(choices) == 2 && current.isEmpty()) {
                            edit.putString(OpenOnStart.KEY, TricolorInput.START_TARGET);
                            OpenOnStart.skipThisBoot(this);
                        }
                    }
                    edit.apply();
                    changed();
                    refresh();
                    refreshTricolorControls();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String tricolorInputId() {
        return choices.getString(TricolorInput.KEY, "");
    }

    private void showTricolorCecPicker() {
        List<TvInputInfo> devices = TricolorInput.cecDevices(this, tricolorInputId());
        String current = tricolorCecMode();
        String[] labels = new String[devices.size() + 2];
        labels[0] = getString(R.string.tricolor_cec_auto);
        labels[1] = getString(R.string.tricolor_cec_use_port);
        int checked = TricolorInput.CEC_AUTO.equals(current) ? 0
                : TricolorInput.CEC_USE_PORT.equals(current) ? 1 : -1;
        for (int i = 0; i < devices.size(); i++) {
            TvInputInfo device = devices.get(i);
            labels[i + 2] = TricolorInput.cecDeviceLabel(this, device);
            if (device.getId().equals(current)) checked = i + 2;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.tricolor_cec)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    String selected = which == 0 ? TricolorInput.CEC_AUTO
                            : which == 1 ? TricolorInput.CEC_USE_PORT : devices.get(which - 2).getId();
                    if (selected.equals(current)) return;
                    choices.edit().putString(TricolorInput.CEC_KEY, selected).apply();
                    changed();
                    refreshTricolorControls();
                })
                .setNeutralButton(R.string.tv_settings,
                        (dialog, which) -> open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String tricolorCecMode() {
        return choices.getString(TricolorInput.CEC_KEY, TricolorInput.CEC_AUTO);
    }

    private void showTricolorRemotePicker() {
        AlertDialog.Builder picker = new AlertDialog.Builder(this)
                .setTitle(R.string.tricolor_remote)
                .setMessage(R.string.tricolor_remote_prompt)
                .setOnKeyListener((dialog, key, event) -> {
                    int scan = event.getScanCode();
                    if (!TricolorRemote.canAssign(key, scan)) return false;
                    if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                        choices.edit().putInt(TricolorRemote.KEY_CODE, key)
                                .putInt(TricolorRemote.SCAN_CODE, scan).apply();
                        changed();
                        refreshTricolorControls();
                        dialog.dismiss();
                    }
                    return true;
                })
                .setNegativeButton(android.R.string.cancel, null);
        if (hasTricolorRemote()) {
            picker.setNeutralButton(R.string.tricolor_remote_clear, (dialog, which) -> {
                choices.edit().remove(TricolorRemote.KEY_CODE).remove(TricolorRemote.SCAN_CODE).apply();
                changed();
                refreshTricolorControls();
            });
        }
        showRemoteCapture(picker);
    }

    private void showSourceRemotePicker() {
        AlertDialog.Builder picker = new AlertDialog.Builder(this).setTitle(R.string.source_remote)
                .setMessage(R.string.source_remote_prompt)
                .setOnKeyListener((dialog, key, event) -> {
                    int scan = event.getScanCode();
                    if (!SourceRemote.canAssign(key, scan)) return false;
                    if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                        choices.edit().putInt(SourceRemote.KEY, key).putInt(SourceRemote.SCAN, scan).apply();
                        refreshRemoteControls();
                        dialog.dismiss();
                    }
                    return true;
                })
                .setNegativeButton(android.R.string.cancel, null);
        if (choices.contains(SourceRemote.KEY)) {
            picker.setNeutralButton(R.string.tricolor_remote_clear, (dialog, button) -> {
                choices.edit().remove(SourceRemote.KEY).remove(SourceRemote.SCAN).apply();
                refreshRemoteControls();
            });
        }
        showRemoteCapture(picker);
    }

    private static void showRemoteCapture(AlertDialog.Builder picker) {
        AlertDialog dialog = picker.create();
        dialog.show();
        TclRemote.captureKeys(dialog);
    }

    private void showRemoteHelper() {
        new AlertDialog.Builder(this).setTitle(R.string.remote_helper)
                .setMessage(R.string.remote_helper_help)
                .setPositiveButton(R.string.settings, (dialog, button) ->
                        open(SystemSettings.intent(this, Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void refreshRemoteControls() {
        int key = choices.getInt(SourceRemote.KEY, TricolorRemote.UNASSIGNED);
        String label = key == TricolorRemote.UNASSIGNED ? getString(R.string.source_remote_standard)
                : getString(R.string.quick_key_codes, key, choices.getInt(SourceRemote.SCAN, 0));
        ((TextView) findViewById(R.id.sourceRemoteChoice)).setText(getString(R.string.source_remote_state, label));
        ((TextView) findViewById(R.id.remoteHelperChoice)).setText(getString(R.string.remote_helper_state,
                getString(HomeKeyService.running != null ? R.string.on : R.string.off)));
    }

    private boolean hasTricolorRemote() {
        return TricolorRemote.canAssign(choices.getInt(TricolorRemote.KEY_CODE, TricolorRemote.UNASSIGNED),
                choices.getInt(TricolorRemote.SCAN_CODE, 0));
    }

    private int hdmiStartMode() {
        if (!TricolorInput.START_TARGET.equals(choices.getString(OpenOnStart.KEY, ""))) return 0;
        return choices.getBoolean(OpenOnStart.HDMI_ON_WAKE_KEY, false) ? 2 : 1;
    }

    private String[] hdmiStartModes() {
        return new String[]{getString(R.string.off), getString(R.string.hdmi_start_boot),
                getString(R.string.hdmi_start_wake)};
    }

    private void showHdmiStartPicker() {
        int current = hdmiStartMode();
        new AlertDialog.Builder(this).setTitle(R.string.hdmi_start)
                .setSingleChoiceItems(hdmiStartModes(), current, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == current) return;
                    saveStartTarget(which == 0 ? "" : TricolorInput.START_TARGET, which == 2);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void saveStartTarget(String target, boolean wakeHdmi) {
        SharedPreferences.Editor edit = choices.edit();
        if (target.isEmpty()) {
            edit.remove(OpenOnStart.KEY);
        } else {
            if (!target.equals(choices.getString(OpenOnStart.KEY, ""))) OpenOnStart.skipThisBoot(this);
            edit.putString(OpenOnStart.KEY, target);
        }
        if (wakeHdmi) edit.putBoolean(OpenOnStart.HDMI_ON_WAKE_KEY, true);
        else edit.remove(OpenOnStart.HDMI_ON_WAKE_KEY);
        edit.apply();
        changed();
        refresh();
        refreshTricolorControls();
    }

    /** Off, the selected Tricolor input when available, and every app with a TV entry point. */
    private void showOpenOnStartPicker() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        TvInputInfo tricolor = TricolorInput.find(this, inputSources, tricolorInputId());
        if (tricolor != null) {
            apps.add(0, new String[]{getString(R.string.tricolor), TricolorInput.START_TARGET});
        }
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    String target = which == 0 ? "" : apps.get(which - 1)[1];
                    if (!target.equals(current)) saveStartTarget(target, false);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The picked source or app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        if (TricolorInput.START_TARGET.equals(pkg)) return getString(R.string.tricolor);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void setAdvanced(boolean enabled) {
        advancedEffects = enabled;
        choices.edit().putBoolean("advanced_effects", enabled).apply();
        changed();
        refresh();
    }

    private void refresh() {
        boolean lite = PerformanceMode.isLite(this);
        String mode = PerformanceMode.selection(this);
        int modeLabel = PerformancePolicy.LITE.equals(mode) ? R.string.performance_lite
                : PerformancePolicy.NORMAL.equals(mode) ? R.string.performance_normal
                : lite ? R.string.performance_auto_lite : R.string.performance_auto_normal;
        ((TextView) findViewById(R.id.performanceModeChoice)).setText(
                getString(R.string.performance_mode_state, getString(modeLabel)));
        TextView shortcut = findViewById(R.id.ambientTricolorChoice);
        boolean ambient = HomeDesign.useAmbient(choices.getString(HomeDesign.KEY, HomeDesign.CLASSIC),
                getResources().getBoolean(R.bool.rtl_menu_bar));
        boolean enabled = choices.getBoolean(HomeDesign.TRICOLOR_SHORTCUT, HomeDesign.DEFAULT_TRICOLOR_SHORTCUT);
        shortcut.setVisibility(ambient ? View.VISIBLE : View.GONE);
        shortcut.setText(getString(R.string.ambient_tricolor_state, getString(enabled ? R.string.on : R.string.off)));
        ((TextView) findViewById(R.id.homeDesignChoice)).setText(getString(R.string.home_design_state,
                getString(HomeDesign.AMBIENT.equals(choices.getString(HomeDesign.KEY, HomeDesign.CLASSIC))
                        ? R.string.home_design_ambient : R.string.home_design_classic)));
        ((TextView) findViewById(R.id.updateSourceChoice)).setText(getString(
                TvUpdates.configured(this) ? R.string.update_source_configured : R.string.update_source));
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + 4);
        }
        for (int i = 0; i < rowChoices.length; i++) {
            rowChoices[i].setSelected(rowsBelowDock == i);
        }
        for (int i = 0; i < dockChoices.length; i++) {
            dockChoices[i].setSelected(dockOpacity == DOCK_OPACITIES[i]);
        }
        for (int i = 0; i < clockChoices.length; i++) {
            clockChoices[i].setSelected(CLOCK_FORMATS[i].equals(clockFormat));
        }
        animationsChoice.setText(getString(R.string.animations_state,
                getString(animations ? R.string.on : R.string.off)));
        advancedChoice.setText(getString(R.string.advanced_effects_state,
                getString(advancedEffects ? R.string.on : R.string.off)));
        animationsChoice.setEnabled(!lite);
        animationsChoice.setFocusable(!lite);
        animationsChoice.setAlpha(lite ? 0.5f : 1f);
        advancedChoice.setEnabled(!lite && animations);
        advancedChoice.setAlpha(!lite && animations ? 1f : 0.5f);
        String wallpaperCurrent = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        wallpaperChoice.setText(getString(R.string.wallpaper_state,
                "none".equals(wallpaperCurrent) ? getString(R.string.wallpaper_none)
                        : wallpaperCurrent != null ? wallpaperCurrent
                        : getString(R.string.wallpaper_theme_default)));
        openOnStartChoice.setText(getString(R.string.open_on_start_state, openOnStartLabel()));
        followThemeChoice.setSelected(!hasOnTvChoices());
        int profile = TvProfile.index(choices);
        ((TextView) findViewById(R.id.tvProfileChoice)).setText(profile < 0 ? getString(R.string.tv_profile)
                : getString(R.string.tv_profile_status, getString(TvProfile.LABELS[profile])));
    }

    private static final int EXPORT_SETTINGS = 41;
    private static final int IMPORT_SETTINGS = 42;

    private void showTvProfiles() {
        CharSequence[] names = new CharSequence[TvProfile.LABELS.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(TvProfile.LABELS[i]);
        new AlertDialog.Builder(this).setTitle(R.string.tv_profile)
                .setSingleChoiceItems(names, TvProfile.index(choices), (dialog, index) -> {
                    dialog.dismiss();
                    String startup = choices.getString(OpenOnStart.KEY, "");
                    TvProfile.apply(choices, index, hdmiStartAllowed);
                    if (!startup.equals(choices.getString(OpenOnStart.KEY, ""))) OpenOnStart.skipThisBoot(this);
                    reloadLocalChoices();
                    changed();
                    refresh();
                    refreshTricolorControls();
                    if (index == 2 && tricolorInputId().isEmpty()) showTricolorInputPicker();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void reloadLocalChoices() {
        Config config = Config.load(this);
        columns = config.columns;
        rowsBelowDock = config.rowsBelowDock;
        dockOpacity = config.dockOpacity;
        clockFormat = config.clockFormat;
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;
    }

    private void showBackupOptions() {
        CharSequence[] labels = {getString(R.string.backup_export), getString(R.string.backup_import),
                getString(R.string.backup_restore_previous)};
        new AlertDialog.Builder(this).setTitle(R.string.backup_settings)
                .setItems(labels, (dialog, item) -> {
                    if(item==2){
                        new AlertDialog.Builder(this).setTitle(R.string.backup_restore_previous)
                            .setMessage(R.string.backup_restore_previous_hint)
                            .setPositiveButton(android.R.string.ok,(d,w)->restorePreviousBackup())
                            .setNegativeButton(android.R.string.cancel,null).show();
                        return;
                    }
                    Intent picker = new Intent(item == 0 ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
                    if (item == 0) picker.putExtra(Intent.EXTRA_TITLE, "my-tv-settings.json");
                    try {
                        startActivityForResult(picker, item == 0 ? EXPORT_SETTINGS : IMPORT_SETTINGS);
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == TvUpdates.INSTALL_ACCESS) {
            if (getPackageManager().canRequestPackageInstalls()) TvUpdates.check(this);
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode != EXPORT_SETTINGS && requestCode != IMPORT_SETTINGS) return;
        android.net.Uri document = data.getData();
        new Thread(() -> {
            boolean succeeded;
            try {
                if (requestCode == EXPORT_SETTINGS) TvBackup.exportSettings(this, document, choices);
                else TvBackup.importSettings(this, document, choices);
                succeeded = true;
            } catch (Exception e) {
                succeeded = false;
            }
            boolean saved = succeeded;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (saved && requestCode == IMPORT_SETTINGS) {
                    reloadLocalChoices();
                    changed();
                    refresh();
                    refreshTricolorControls();
                }
                Toast.makeText(this, saved ? R.string.backup_done : R.string.backup_failed, Toast.LENGTH_LONG).show();
            });
        }, "launcher-backup").start();
    }

    private void restorePreviousBackup(){
        new Thread(()->{
            boolean succeeded;
            try{TvBackup.restorePrevious(this,choices);succeeded=true;}
            catch(Exception unavailable){succeeded=false;}
            boolean saved=succeeded;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                if(saved){reloadLocalChoices();changed();refresh();refreshTricolorControls();}
                Toast.makeText(this,saved?R.string.backup_done:R.string.backup_failed,Toast.LENGTH_LONG).show();
            });
        },"launcher-rollback").start();
    }

    private void refreshTricolorControls() {
        String tricolorId = tricolorInputId();
        boolean hasPin = !tricolorId.isEmpty();
        tricolorInputChoice.setVisibility(hasPin || !TricolorInput.ports(this, inputSources).isEmpty()
                ? View.VISIBLE : View.GONE);
        TvInputInfo tricolor = TricolorInput.find(this, inputSources, tricolorId);
        tricolorInputChoice.setText(getString(R.string.tricolor_input_state,
                tricolor != null ? TricolorInput.label(this, tricolor)
                        : getString(hasPin ? R.string.not_available : R.string.off)));
        tricolorCecChoice.setVisibility(hasPin ? View.VISIBLE : View.GONE);
        tricolorRemoteChoice.setVisibility(hasPin ? View.VISIBLE : View.GONE);
        hdmiStartChoice.setVisibility(hasPin && hdmiStartAllowed ? View.VISIBLE : View.GONE);
        hdmiStartChoice.setText(getString(R.string.hdmi_start_state, hdmiStartModes()[hdmiStartMode()]));
        if (!hasPin) return;
        tricolorRemoteChoice.setText(getString(R.string.tricolor_remote_state,
                getString(hasTricolorRemote() ? R.string.tricolor_remote_assigned : R.string.tricolor_remote_unassigned)));
        String mode = tricolorCecMode();
        List<TvInputInfo> devices = TricolorInput.cecDevices(this, tricolorId);
        TvInputInfo cec = TricolorInput.selectedCecDevice(mode, devices);
        String status = cec != null ? TricolorInput.cecDeviceLabel(this, cec)
                : getString(TricolorInput.CEC_USE_PORT.equals(mode) ? R.string.tricolor_cec_use_port
                : TricolorInput.CEC_AUTO.equals(mode) && devices.size() > 1 ? R.string.tricolor_cec_multiple
                : R.string.tricolor_cec_missing);
        tricolorCecChoice.setText(getString(R.string.tricolor_cec_state, status));
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(OpenOnStart.KEY);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
