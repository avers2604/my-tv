package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * The panel the remote's Settings button opens when {@code settings_key_panel} is on (HomeKeyService):
 * a few glass rows under the Settings pill, over Home or whatever app is playing. Translucent and in a
 * task of its own, so the app behind keeps running and Back returns to it. Pressing Settings again
 * closes the panel.
 */
public final class QuickSettingsActivity extends Activity {
    private static final int WATCH_ACCESS = 1;
    private String requestingContentKey;
    private TextView sharedWatchingStatus;
    private TextView appPreviewStatus;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }


    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_quick_settings);
        if (getResources().getBoolean(R.bool.rtl_menu_bar)) {
            View panel = findViewById(R.id.panel);
            android.widget.FrameLayout.LayoutParams position =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            position.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
            int inset = position.getMarginEnd();
            position.setMarginEnd(0);
            position.setMargins(inset, position.topMargin, 0, position.bottomMargin);
            panel.setLayoutParams(position);
        }
        findViewById(R.id.scrim).setOnClickListener(v -> finish());
        LinearLayout rows = findViewById(R.id.rows);
        Config config = Config.load(this);
        SharedPreferences choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        String portId = choices.getString(TricolorInput.KEY, "");
        String cecMode = choices.getString(TricolorInput.CEC_KEY, TricolorInput.CEC_AUTO);
        TvInputInfo port = TricolorInput.find(this, config.inputSources, portId);
        if (!portId.isEmpty()) {
            addRow(rows, R.drawable.ic_input, R.string.tricolor,
                    port == null ? getString(R.string.not_available) : TricolorInput.label(this, port), () -> {
                        if (TvActionDispatcher.execute(this, TvAction.TRICOLOR)
                                == TvActionDispatcher.Result.SENT) finish();
                        else Toast.makeText(this, R.string.tricolor_input_missing, Toast.LENGTH_SHORT).show();
                    });
        }
        TvInputManager manager = getSystemService(TvInputManager.class);
        boolean passthrough = manager != null && manager.getTvInputList().stream()
                .anyMatch(input -> input.isPassthroughInput() && !input.isHidden(this));
        if (config.topMenu || (config.showInputsPill && (passthrough || !config.sourcePanelService.isEmpty()))) {
            addRow(rows, R.drawable.ic_input, R.string.inputs, 0,
                    new Intent(this, MainActivity.class).setAction(MainActivity.ACTION_VIEW_INPUTS));
        }
        addRow(rows, R.drawable.ic_apps, R.string.check_updates, 0,
                new Intent(this, MainActivity.class).setAction(MainActivity.ACTION_CHECK_UPDATES));
        addRow(rows, R.drawable.ic_apps, R.string.disk_apks, 0, new Intent(this, DiskApksActivity.class));
        addRow(rows, R.drawable.ic_picture, R.string.camera_title, 0, new Intent(this, CameraSettingsActivity.class));
        sharedWatchingStatus = addRow(rows, R.drawable.ic_apps, R.string.watch_shared,
                getString(Watching.sharedEnabled(this) ? R.string.on : R.string.off),
                () -> toggleContent(Watching.SHOW_SHARED, R.string.watch_shared, R.string.watch_permission_explanation));
        appPreviewStatus = addRow(rows, R.drawable.ic_picture, R.string.preview_apps,
                getString(Watching.enabled(this, Watching.SHOW_PREVIEWS) ? R.string.on : R.string.off),
                () -> toggleContent(Watching.SHOW_PREVIEWS, R.string.preview_apps, R.string.preview_permission_explanation));
        addRow(rows, R.drawable.ic_input, R.string.quick_diagnostics, null,
                () -> showDiagnostics(choices, port, cecMode));
        addRow(rows, R.drawable.ic_settings, R.string.tv_settings, 0, SystemSettings.intent(this, Settings.ACTION_SETTINGS));
        addRow(rows, R.drawable.ic_picture, R.string.quick_picture, null,
                () -> openAction(TvAction.PICTURE));
        addRow(rows, R.drawable.ic_wifi, R.string.quick_network, 0, SystemSettings.intent(this, Settings.ACTION_WIFI_SETTINGS));
        addRow(rows, R.drawable.ic_settings, R.string.quick_bluetooth, 0,
                SystemSettings.intent(this, Settings.ACTION_BLUETOOTH_SETTINGS));
        addRow(rows, R.drawable.ic_settings, R.string.quick_sound, null,
                () -> openAction(TvAction.SOUND));
        addRow(rows, R.drawable.ic_settings, R.string.av_output_controls, null,
                () -> AvOutputControls.show(this));
        addRow(rows, R.drawable.ic_picture, R.string.av_calibration, 0,
                new Intent(this, AvCalibrationActivity.class));
        addRow(rows, R.drawable.ic_picture, R.string.av_profiles, null,
                () -> AvProfiles.show(this));
        addRow(rows, R.drawable.ic_picture, R.string.av_capabilities, null,
                () -> AvDiagnostics.show(this));
        Intent nativeAv = SystemSettings.tclNativeAvIntent(this);
        if (nativeAv != null) {
            addRow(rows, R.drawable.ic_picture, R.string.av_native_settings, 0, nativeAv);
        }
        addRow(rows, R.drawable.ic_picture, R.string.ambient_catalog_title, null, this::showAmbientCatalog);
        addRow(rows,R.drawable.ic_picture,R.string.ambient_photos,null,()->{
            try{startActivity(new Intent(this,PhotoAmbientActivity.class));finish();}
            catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();}
        });
        addRow(rows,R.drawable.ic_picture,R.string.ambient_home_wallpaper,
            getString(HomeLiveWallpaper.enabled(choices.getString(HomeLiveWallpaper.KEY,HomeLiveWallpaper.STATIC))
                ?R.string.on:R.string.off),()->showHomeWallpaperChoice(choices));
        addRow(rows,R.drawable.ic_settings,R.string.ambient_effects,null,()->showLiveEffects(choices));
        addRow(rows,R.drawable.ic_settings,R.string.ambient_benchmark,null,this::showAmbientBenchmark);
        addRow(rows,R.drawable.ic_settings,R.string.ambient_fault_history,null,this::showAmbientFaultHistory);
        addRow(rows,R.drawable.ic_settings,R.string.home_probe_title,null,this::showHomeProbe);
        addRow(rows,R.drawable.ic_settings,R.string.gles_lab_title,null,()->{
            try{startActivity(new Intent(this,GlesLabActivity.class));finish();}
            catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();}
        });
        addRow(rows,R.drawable.ic_settings,R.string.focus_lab_title,null,()->{
            try{startActivity(new Intent(this,FocusLabActivity.class));finish();}
            catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();}
        });
        int sleepMinutes = SleepTimer.minutesLeft(this);
        TextView sleepStatus = addRow(rows, R.drawable.ic_settings, R.string.sleep_timer,
                sleepMinutes > 0 ? getString(R.string.watch_remaining, sleepMinutes) : getString(R.string.off),
                this::showSleepTimer);
        sleepStatus.setId(R.id.quickSleepStatus);
        android.os.StatFs disk = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
        addRow(rows, R.drawable.ic_apps, R.string.quick_storage,
                android.text.format.Formatter.formatFileSize(this, disk.getAvailableBytes()),
                () -> openSystem(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        addRow(rows, R.drawable.ic_apps, R.string.quick_apps, R.string.quick_apps_hint,
                SystemSettings.intent(this, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        // Through Home, so it rebuilds with the new choices when Launcher settings closes.
        addRow(rows, R.drawable.ic_home_settings, R.string.launcher_settings, 0,
                new Intent(this, MainActivity.class).setAction(MainActivity.ACTION_LAUNCHER_SETTINGS));
        rows.getChildAt(0).requestFocus();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return TclRemote.handle(this, event) || SourceRemote.handle(this, event, true)
                || super.dispatchKeyEvent(event);
    }

    /** Settings pressed again while the panel is up. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        finish();
    }

    /** Anything else taking the screen (Home, an app, a screensaver) closes the panel. */
    @Override
    @SuppressWarnings("deprecation")
    protected void onPause() {
        super.onPause();
        if (requestingContentKey == null) {
            finish();
            overridePendingTransition(0, 0);
        }
    }

    private void addRow(LinearLayout rows, int icon, int title, int status, Intent target) {
        addRow(rows, icon, title, status == 0 ? null : getString(status), () -> {
            try {
                startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
            }
            finish();
        });
    }

    private TextView addRow(LinearLayout rows, int icon, int title, CharSequence status, Runnable action) {
        View row = getLayoutInflater().inflate(R.layout.item_input, rows, false);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.title)).setText(title);
        row.findViewById(R.id.dot).setVisibility(View.GONE);
        TextView hint = row.findViewById(R.id.status);
        hint.setMaxWidth((int) (140 * getResources().getDisplayMetrics().density));
        hint.setSingleLine(true);
        hint.setEllipsize(TextUtils.TruncateAt.END);
        if (status != null) hint.setText(status);
        else hint.setVisibility(View.GONE);
        row.setOnClickListener(v -> action.run());
        rows.addView(row);
        return hint;
    }

    private void showHomeWallpaperChoice(SharedPreferences choices){
        boolean enabled=HomeLiveWallpaper.enabled(choices.getString(HomeLiveWallpaper.KEY,HomeLiveWallpaper.STATIC));
        String playback=choices.getString(ScenePlayback.MODE,ScenePlayback.FIXED);
        LiveSceneOptions.Scene current=LiveSceneOptions.scene(choices.getString(LiveSceneOptions.SCENE,null));
        LiveSceneOptions.Scene[] scenes=LiveSceneOptions.Scene.values();
        CharSequence[] labels=new CharSequence[scenes.length+3];
        labels[0]=getString(R.string.ambient_home_static);
        labels[1]=getString(R.string.ambient_scene_rotate);
        labels[2]=getString(R.string.ambient_scene_schedule);
        String[] ids=new String[labels.length];
        for(int i=0;i<scenes.length;i++){labels[i+3]=getString(sceneLabel(scenes[i]));ids[i+3]=scenes[i].id;}
        int selected=!enabled?0:ScenePlayback.ROTATE.equals(playback)?1:
            ScenePlayback.SCHEDULE.equals(playback)?2:current.ordinal()+3;
        new AlertDialog.Builder(this).setTitle(R.string.ambient_home_wallpaper)
            .setAdapter(new SceneGalleryAdapter(this,labels,ids,selected),(dialog,index)->{
                dialog.dismiss();
                if(isFinishing()||index<0||index>=labels.length)return;
                if(index==0){
                    choices.edit().putString(HomeLiveWallpaper.KEY,HomeLiveWallpaper.STATIC)
                        .putBoolean(LiveSceneOptions.AUTO,false).putString(ScenePlayback.MODE,ScenePlayback.FIXED)
                        .putLong(Config.SETTINGS_REVISION_KEY,choices.getLong(Config.SETTINGS_REVISION_KEY,0)+1).apply();
                    finish();return;
                }
                if(index==1){showRotationFavorites(choices);return;}
                if(index==2){showScheduleDay(choices);return;}
                LiveSceneOptions.Scene chosen=scenes[index-3];
                new AlertDialog.Builder(this).setTitle(sceneLabel(chosen))
                    .setMessage(R.string.ambient_preview_hint)
                    .setPositiveButton(R.string.ambient_apply,(d,w)->{
                        applyHomeScene(choices,chosen.id);finish();
                    })
                    .setNeutralButton(R.string.ambient_preview,(d,w)->{
                        Intent target=new Intent(this,ClockActivity.class)
                            .putExtra(AmbientCatalog.EXTRA_SCENE,chosen.id)
                            .putExtra(ClockActivity.EXTRA_PREVIEW,true);
                        try{startActivity(target);finish();}
                        catch(ActivityNotFoundException|SecurityException e){
                            Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(android.R.string.cancel,null).show();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    static void applyHomeScene(SharedPreferences choices,String id){
        if(!LiveSceneOptions.isScene(id))return;
        choices.edit().putString(HomeLiveWallpaper.KEY,HomeLiveWallpaper.WEATHER)
            .putString(LiveSceneOptions.SCENE,id).putBoolean(LiveSceneOptions.AUTO,false)
            .putString(ScenePlayback.MODE,ScenePlayback.FIXED)
            .putLong(Config.SETTINGS_REVISION_KEY,choices.getLong(Config.SETTINGS_REVISION_KEY,0)+1).apply();
    }

    private void savePlayback(SharedPreferences choices,SharedPreferences.Editor edit,String mode){
        edit.putString(HomeLiveWallpaper.KEY,HomeLiveWallpaper.WEATHER)
            .putBoolean(LiveSceneOptions.AUTO,false).putString(ScenePlayback.MODE,mode)
            .putLong(Config.SETTINGS_REVISION_KEY,choices.getLong(Config.SETTINGS_REVISION_KEY,0)+1).apply();
        finish();
    }

    private CharSequence[] liveLabels(){
        LiveSceneOptions.Scene[] scenes=LiveSceneOptions.Scene.values();
        CharSequence[] labels=new CharSequence[scenes.length];
        for(int i=0;i<scenes.length;i++)labels[i]=getString(sceneLabel(scenes[i]));
        return labels;
    }

    private void showRotationFavorites(SharedPreferences choices){
        LiveSceneOptions.Scene[] scenes=LiveSceneOptions.Scene.values();
        java.util.Set<String> old=choices.getStringSet(ScenePlayback.FAVORITES,null);
        boolean[] selected=new boolean[scenes.length];
        for(int i=0;i<scenes.length;i++)selected[i]=old==null||old.contains(scenes[i].id);
        new AlertDialog.Builder(this).setTitle(R.string.ambient_favorites)
            .setMultiChoiceItems(liveLabels(),selected,(d,i,checked)->selected[i]=checked)
            .setPositiveButton(android.R.string.ok,(d,w)->{
                java.util.Set<String> ids=new java.util.HashSet<>();
                for(int i=0;i<scenes.length;i++)if(selected[i])ids.add(scenes[i].id);
                if(ids.isEmpty()){Toast.makeText(this,R.string.ambient_favorites_empty,Toast.LENGTH_SHORT).show();return;}
                int[] minutes={5,15,30,60};
                CharSequence[] labels=new CharSequence[minutes.length];
                for(int i=0;i<minutes.length;i++)labels[i]=getString(R.string.ambient_interval_minutes,minutes[i]);
                new AlertDialog.Builder(this).setTitle(R.string.ambient_interval)
                    .setItems(labels,(dialog,index)->savePlayback(choices,choices.edit()
                        .putStringSet(ScenePlayback.FAVORITES,ids).putInt(ScenePlayback.INTERVAL,minutes[index]),ScenePlayback.ROTATE))
                    .setNegativeButton(android.R.string.cancel,null).show();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showScheduleDay(SharedPreferences choices){
        LiveSceneOptions.Scene[] scenes=LiveSceneOptions.Scene.values();
        new AlertDialog.Builder(this).setTitle(R.string.ambient_schedule_day)
            .setItems(liveLabels(),(d,i)->new AlertDialog.Builder(this).setTitle(R.string.ambient_schedule_night)
                .setItems(liveLabels(),(dialog,j)->showScheduleTimes(choices,scenes[i].id,scenes[j].id))
                .setNegativeButton(android.R.string.cancel,null).show())
            .setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showScheduleTimes(SharedPreferences choices,String day,String night){
        int dayStart=ScenePlayback.minute(choices.getInt(ScenePlayback.DAY_START,ScenePlayback.DEFAULT_DAY),ScenePlayback.DEFAULT_DAY);
        int nightStart=ScenePlayback.minute(choices.getInt(ScenePlayback.NIGHT_START,ScenePlayback.DEFAULT_NIGHT),ScenePlayback.DEFAULT_NIGHT);
        android.app.TimePickerDialog first=new android.app.TimePickerDialog(this,(view,h,m)->{
            int start=h*60+m;
            android.app.TimePickerDialog second=new android.app.TimePickerDialog(this,(v,h2,m2)->{
                int end=h2*60+m2;
                if(start==end){Toast.makeText(this,R.string.ambient_schedule_invalid,Toast.LENGTH_SHORT).show();return;}
                savePlayback(choices,choices.edit().putString(ScenePlayback.DAY,day).putString(ScenePlayback.NIGHT,night)
                    .putInt(ScenePlayback.DAY_START,start).putInt(ScenePlayback.NIGHT_START,end),ScenePlayback.SCHEDULE);
            },nightStart/60,nightStart%60,true);
            second.setTitle(R.string.ambient_night_start);second.show();
        },dayStart/60,dayStart%60,true);
        first.setTitle(R.string.ambient_day_start);first.show();
    }

    private static int sceneLabel(LiveSceneOptions.Scene scene){
        switch(scene){
            case CITY:return R.string.ambient_scene_city;
            case COAST:return R.string.ambient_scene_coast;
            case AURORA:return R.string.ambient_scene_aurora;
            case SPACE:return R.string.ambient_scene_space;
            case ABSTRACT:return R.string.ambient_scene_abstract;
            case FIREPLACE:return R.string.ambient_scene_fireplace;
            case AQUARIUM:return R.string.ambient_scene_aquarium;
            case WINDOW:return R.string.ambient_scene_window;
            default:return R.string.ambient_scene_lake;
        }
    }

    private void showHomeProbe(){
        HomeFrameProbe.Report report=HomeFrameProbe.last;
        String message=getString(R.string.home_probe_hint);
        if(report!=null){
            HomeFrameStats.Result r=report.result;
            if(r==null||r.frames==0)message+="\n\n"+getString(R.string.home_probe_empty);
            else message+="\n\n"+getString(R.string.home_probe_result,report.lite?"Lite":"Normal",
                report.elapsedMs/1000.0,r.frames,r.jank,100.0*r.jank/r.frames,r.meanMs,r.p95Ms);
        }
        new AlertDialog.Builder(this).setTitle(R.string.home_probe_title).setMessage(message)
            .setPositiveButton(R.string.home_probe_start,(d,w)->{
                HomeFrameProbe.arm();finish();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private String diagnosticMiB(long kib){
        return kib<0?getString(R.string.ambient_benchmark_unknown):Long.toString(kib/1024L);
    }

    private void showAmbientFaultHistory(){
        AmbientFaultCodec.Event[] entries=AmbientFaultReporter.entries(this);
        StringBuilder text=new StringBuilder(getString(R.string.ambient_fault_hint));
        if(entries.length==0)text.append("\n\n").append(getString(R.string.ambient_fault_empty));
        for(int i=entries.length-1;i>=0;i--){
            AmbientFaultCodec.Event e=entries[i];
            String date=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.MEDIUM).format(new java.util.Date(e.timestampMs));
            int component=e.component==AmbientFaultHistory.Component.PHOTO_BASE?R.string.ambient_fault_base:
                e.component==AmbientFaultHistory.Component.PHOTO_NATURE?R.string.ambient_fault_nature:
                e.component==AmbientFaultHistory.Component.HOME_STARTUP?R.string.ambient_fault_startup:R.string.ambient_fault_scene;
            int kind=e.kind==AmbientFaultHistory.Kind.MEMORY?R.string.ambient_fault_memory:
                e.kind==AmbientFaultHistory.Kind.RECOVERY?R.string.ambient_fault_recovery:R.string.ambient_fault_runtime;
            text.append("\n\n").append(getString(R.string.ambient_fault_entry,date,getString(component),getString(kind)));
        }
        new AlertDialog.Builder(this).setTitle(R.string.ambient_fault_history).setMessage(text.toString())
            .setNeutralButton(R.string.ambient_fault_clear,(d,w)->{
                AmbientFaultReporter.clear(this);
                showAmbientFaultHistory();
            }).setPositiveButton(android.R.string.ok,null).show();
    }

    private void showAmbientBenchmark(){
        AmbientBenchmark.Report report=AmbientBenchmark.last;
        String message=getString(R.string.ambient_benchmark_hint);
        if(report!=null){
            AmbientDiagnostics.Result session=report.diagnostics;
            String label=getString(sceneLabel(LiveSceneOptions.scene(report.scene)));
            if(session!=null&&session.frames>0){
                message+="\n\n"+getString(R.string.ambient_benchmark_long_result,
                    label,report.backend,report.weak?"Lite":"Full",report.width,report.height,
                    session.frames,session.drawsPerSecond(),session.targetDrawsPerSecond(),session.meanMs(),
                    session.p95UpperMs()>1000?">1000":"≤"+session.p95UpperMs(),
                    session.stallIntervals,session.stallMs,
                    diagnosticMiB(session.firstJavaKiB)+"/"+diagnosticMiB(session.lastJavaKiB)+"/"+diagnosticMiB(session.peakJavaKiB),
                    diagnosticMiB(session.firstNativeKiB)+"/"+diagnosticMiB(session.lastNativeKiB)+"/"+diagnosticMiB(session.peakNativeKiB),
                    diagnosticMiB(session.minAvailableKiB),
                    session.maxThermal<0?getString(R.string.ambient_benchmark_unknown):Integer.toString(session.maxThermal),
                    java.util.Arrays.toString(session.tierFrames),session.changes,session.sceneChanges,session.samples,
                    session.saverSamples,session.lowMemorySamples);
            }else{
                message+="\n\n"+getString(R.string.ambient_benchmark_result,label,report.backend,report.weak?"Lite":"Full",
                    report.width,report.height,report.stats.frames,report.stats.drawsPerSecond,
                    report.stats.meanMs,report.stats.p95Ms,report.heapMiB,report.totalRamMiB);
            }
        }
        new AlertDialog.Builder(this).setTitle(R.string.ambient_benchmark).setMessage(message)
            .setPositiveButton(R.string.ambient_benchmark_run,(d,w)->{
                if(getSharedPreferences(Config.SETTINGS_NAME,MODE_PRIVATE).getBoolean(AmbientSafety.KEY,false)){
                    Toast.makeText(this,R.string.ambient_benchmark_safe_mode,Toast.LENGTH_LONG).show();
                    return;
                }
                LiveSceneOptions.Scene[] scenes=LiveSceneOptions.Scene.values();
                new AlertDialog.Builder(this).setTitle(R.string.ambient_benchmark_run)
                    .setItems(liveLabels(),(dialog,index)->{
                        Intent target=new Intent(this,ClockActivity.class)
                            .putExtra(AmbientCatalog.EXTRA_SCENE,scenes[index].id)
                            .putExtra(ClockActivity.EXTRA_BENCHMARK,true);
                        try{startActivity(target);finish();}
                        catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();}
                    }).setNegativeButton(android.R.string.cancel,null).show();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showLiveEffects(SharedPreferences choices){
        String[] keys={LiveSceneOptions.WEATHER,LiveSceneOptions.DAYLIGHT,LiveSceneOptions.SEASON,LiveSceneOptions.WIND,GpuScenePolicy.KEY,AmbientSafety.KEY};
        CharSequence[] labels={getString(R.string.ambient_effect_weather),getString(R.string.ambient_effect_daylight),
            getString(R.string.ambient_effect_season),getString(R.string.ambient_effect_wind),getString(R.string.ambient_effect_gpu),
            getString(R.string.ambient_effect_safe)};
        boolean[] selected=new boolean[keys.length];
        for(int i=0;i<keys.length;i++)selected[i]=choices.getBoolean(keys[i],!AmbientSafety.KEY.equals(keys[i]));
        new AlertDialog.Builder(this).setTitle(R.string.ambient_effects)
            .setMultiChoiceItems(labels,selected,(dialog,index,checked)->selected[index]=checked)
            .setPositiveButton(android.R.string.ok,(dialog,which)->{
                SharedPreferences.Editor edit=choices.edit();
                for(int i=0;i<keys.length;i++)edit.putBoolean(keys[i],selected[i]);
                edit.putLong(Config.SETTINGS_REVISION_KEY,choices.getLong(Config.SETTINGS_REVISION_KEY,0)+1).apply();
                finish();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showAmbientCatalog() {
        Intent cabin = OpenOnStart.intent(getPackageManager(), AmbientCatalog.CABIN_PACKAGE);
        AmbientCatalog.Scene[] scenes = AmbientCatalog.available(cabin != null);
        CharSequence[] labels = new CharSequence[scenes.length];
        for (int i=0;i<scenes.length;i++) {
            switch(scenes[i]) {
                case HOME_CLOCK: labels[i]=getString(R.string.ambient_catalog_clock);break;
                case BLACK_CLOCK: labels[i]=getString(R.string.ambient_catalog_black);break;
                case LIVE_WEATHER: labels[i]=getString(R.string.ambient_scene_lake);break;
                case LIVE_CITY: labels[i]=getString(R.string.ambient_scene_city);break;
                case LIVE_COAST: labels[i]=getString(R.string.ambient_scene_coast);break;
                case LIVE_AURORA: labels[i]=getString(R.string.ambient_scene_aurora);break;
                case LIVE_SPACE: labels[i]=getString(R.string.ambient_scene_space);break;
                case LIVE_ABSTRACT: labels[i]=getString(R.string.ambient_scene_abstract);break;
                case LIVE_FIREPLACE: labels[i]=getString(R.string.ambient_scene_fireplace);break;
                case LIVE_AQUARIUM: labels[i]=getString(R.string.ambient_scene_aquarium);break;
                case LIVE_WINDOW: labels[i]=getString(R.string.ambient_scene_window);break;
                case WINTER_CABIN: labels[i]=getString(R.string.ambient_catalog_cabin);break;
                default: labels[i]=getString(R.string.ambient_catalog_system);
            }
        }
        String[] ids=new String[scenes.length];
        for(int i=0;i<scenes.length;i++)if(LiveSceneOptions.isScene(scenes[i].id))ids[i]=scenes[i].id;
        new AlertDialog.Builder(this).setTitle(R.string.ambient_catalog_title)
            .setAdapter(new SceneGalleryAdapter(this,labels,ids,-1),(dialog,index)->{
                if(isFinishing()||index<0||index>=scenes.length)return;
                AmbientCatalog.Scene scene=scenes[index];
                Intent target;
                if(scene==AmbientCatalog.Scene.HOME_CLOCK||scene==AmbientCatalog.Scene.BLACK_CLOCK||LiveSceneOptions.isScene(scene.id)){
                    target=new Intent(this,ClockActivity.class).putExtra(AmbientCatalog.EXTRA_SCENE,scene.id);
                }else if(scene==AmbientCatalog.Scene.WINTER_CABIN){
                    target=OpenOnStart.intent(getPackageManager(),AmbientCatalog.CABIN_PACKAGE);
                }else{
                    target=SystemSettings.intent(this,Settings.ACTION_DREAM_SETTINGS);
                }
                if(target==null){Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();return;}
                try{startActivity(target);finish();}
                catch(ActivityNotFoundException|SecurityException e){
                    Toast.makeText(this,R.string.not_available,Toast.LENGTH_SHORT).show();
                }
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void showSleepTimer() {
        if (!SleepTimer.available() && SleepTimer.minutesLeft(this) == 0) {
            new AlertDialog.Builder(this).setTitle(R.string.sleep_timer)
                    .setMessage(R.string.sleep_unavailable)
                    .setPositiveButton(R.string.settings, (dialog, button) -> openSystem(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    .setNegativeButton(android.R.string.cancel, null).show();
            return;
        }
        CharSequence[] labels = new CharSequence[SleepTimer.DURATIONS.length];
        labels[0] = getString(R.string.off);
        for (int i = 1; i < labels.length; i++) labels[i] = getString(R.string.sleep_minutes, SleepTimer.DURATIONS[i]);
        new AlertDialog.Builder(this).setTitle(R.string.sleep_timer)
                .setItems(labels, (dialog, item) -> {
                    int minutes = SleepTimer.DURATIONS[item];
                    if (minutes > 0 && !SleepTimer.available()) {
                        Toast.makeText(this, R.string.sleep_unavailable, Toast.LENGTH_LONG).show();
                        return;
                    }
                    SleepTimer.set(this, minutes);
                    ((TextView) findViewById(R.id.quickSleepStatus)).setText(
                            minutes == 0 ? getString(R.string.off) : getString(R.string.watch_remaining, minutes));
                }).show();
    }

    private void openAction(TvAction action) {
        TvActionDispatcher.Result result = TvActionDispatcher.execute(this, action);
        TvActionDispatcher.feedback(this, result, false);
        if (result == TvActionDispatcher.Result.SENT) finish();
    }

    private void openSystem(String action) {
        try {
            startActivity(SystemSettings.intent(this, action));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleContent(String key, int title, int explanation) {
        if (Watching.enabled(this, key)) {
            setContentEnabled(key, false);
        } else if (checkSelfPermission(Watching.READ_LISTINGS) == PackageManager.PERMISSION_GRANTED) {
            setContentEnabled(key, true);
        } else if (requestingContentKey == null) {
            new AlertDialog.Builder(this).setTitle(title).setMessage(explanation)
                    .setPositiveButton(R.string.enable, (dialog, which) -> {
                        requestingContentKey = key;
                        requestPermissions(new String[]{Watching.READ_LISTINGS}, WATCH_ACCESS);
                    })
                    .setNegativeButton(android.R.string.cancel, null).show();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != WATCH_ACCESS || requestingContentKey == null) return;
        String key = requestingContentKey;
        requestingContentKey = null;
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        setContentEnabled(key, granted);
        if (!granted) Toast.makeText(this, R.string.watch_permission_missing, Toast.LENGTH_LONG).show();
    }

    private void setContentEnabled(String key, boolean enabled) {
        getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE).edit().putBoolean(key, enabled).apply();
        TextView status = Watching.SHOW_PREVIEWS.equals(key) ? appPreviewStatus : sharedWatchingStatus;
        status.setText(enabled ? R.string.on : R.string.off);
    }

    private void showDiagnostics(SharedPreferences choices, TvInputInfo port, String cecMode) {
        String portLabel = getString(R.string.off);
        String receiverLabel = getString(R.string.tricolor_cec_missing);
        if (port != null) {
            portLabel = TricolorInput.label(this, port);
            TvInputInfo receiver = TricolorInput.selectedCecDevice(cecMode, TricolorInput.cecDevices(this, port.getId()));
            if (receiver != null) receiverLabel = TricolorInput.cecDeviceLabel(this, receiver);
            else if (TricolorInput.CEC_USE_PORT.equals(cecMode)) receiverLabel = getString(R.string.tricolor_cec_use_port);
        }
        int key = choices.getInt(TricolorRemote.KEY_CODE, TricolorRemote.UNASSIGNED);
        int scan = choices.getInt(TricolorRemote.SCAN_CODE, 0);
        String button = TricolorRemote.canAssign(key, scan) ? getString(R.string.quick_key_codes, key, scan)
                : getString(R.string.tricolor_remote_unassigned);
        String summary = getString(R.string.quick_diagnostics_summary, Build.MODEL, Build.VERSION.RELEASE,
                portLabel, receiverLabel, button)
                + "\n" + getString(R.string.hdmi_last_status, getString(HdmiStart.lastStatus(this)))
                + "\n" + getString(R.string.remote_helper_state,
                        getString(HomeKeyService.running != null ? R.string.on : R.string.off));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.quick_diagnostics)
                .setMessage(summary + "\n\n" + getString(R.string.quick_diagnostics_prompt))
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (!TricolorRemote.canAssign(keyCode, event.getScanCode())
                    && !SourceRemote.canAssign(keyCode, event.getScanCode())) return false;
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                dialog.setMessage(summary + "\n\n" + getString(R.string.quick_last_key, keyCode, event.getScanCode()));
            }
            return true;
        });
        dialog.show();
        TclRemote.captureKeys(dialog);
    }
}
