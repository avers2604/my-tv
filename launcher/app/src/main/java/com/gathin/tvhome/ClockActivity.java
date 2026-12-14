package com.gathin.tvhome;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

/**
 * The clock screensaver shown by Home itself after home_idle_clock_minutes without input. Some TVs' own
 * screens (CVTE's live TV) do not keep the screen on, so the system screensaver would cut into programmes;
 * automatic starts remain Home-only. An explicit Ambient catalog selection may also open it. Any key exits.
 */
public class ClockActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }


    private ClockScene scene;
    private LiveWeatherView liveWeather;
    private boolean sceneOnly,preview;
    private int previewOkDown=-1;
    private String selectedScene;
    static final String EXTRA_PREVIEW="com.gathin.tvhome.live_preview";
    static final String EXTRA_BENCHMARK="com.gathin.tvhome.live_benchmark";

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dream_clock);
        Config cfg=Config.load(this);
        ClockFormat.apply(getWindow().getDecorView(),cfg.clockFormat);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
        scene = new ClockScene(getWindow().getDecorView());
        String selected=getIntent().getStringExtra(AmbientCatalog.EXTRA_SCENE);
        selectedScene=selected;
        preview=getIntent().getBooleanExtra(EXTRA_PREVIEW,false)&&LiveSceneOptions.isScene(selected);
        boolean benchmark=getIntent().getBooleanExtra(EXTRA_BENCHMARK,false)&&LiveSceneOptions.isScene(selected);
        // Only the owner-started diagnostic session keeps its foreground window awake.
        if(benchmark)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sceneOnly=preview||benchmark||LiveSceneOptions.sceneOnly(selected);
        if(sceneOnly)findViewById(R.id.dreamContent).setVisibility(View.GONE);
        if(LiveSceneOptions.isScene(selected)){
            scene.useBlackBackground();
            View background=findViewById(R.id.dreamAmbient);
            android.widget.FrameLayout parent=(android.widget.FrameLayout)background.getParent();
            liveWeather=new LiveWeatherView(this);
            liveWeather.setScene(selected);
            liveWeather.setMotionEnabled(benchmark||cfg.liveSceneMotion);
            if(benchmark)liveWeather.enableBenchmark();
            parent.addView(liveWeather,parent.indexOfChild(background)+1,
                new android.widget.FrameLayout.LayoutParams(-1,-1));
        }else if(AmbientCatalog.blackClock(selected))scene.useBlackBackground();
        else scene.useHomeWallpaper(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(!sceneOnly)scene.start();
        if(liveWeather!=null)liveWeather.setActive(true);
    }

    @Override
    protected void onPause() {
        previewOkDown=-1;
        if(liveWeather!=null){liveWeather.setActive(false);liveWeather.finishBenchmark();}
        scene.stop();
        super.onPause();
        finish();   // never left behind in the back stack
    }

    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(!hasFocus)previewOkDown=-1;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // A preview applies only after a new deliberate OK down/up pair in this Activity.
        if(preview){
            int code=event.getKeyCode();
            boolean ok=code==KeyEvent.KEYCODE_DPAD_CENTER||code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_NUMPAD_ENTER;
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)previewOkDown=ok?code:-1;
            if(event.getAction()==KeyEvent.ACTION_UP){
                if(ok&&hasWindowFocus()&&AmbientLifecycle.applyKey(previewOkDown,code,event.isCanceled()))QuickSettingsActivity.applyHomeScene(
                    getSharedPreferences(Config.SETTINGS_NAME,MODE_PRIVATE),selectedScene);
                previewOkDown=-1;finish();
            }
            return true;
        }
        // The key that wakes the clock should not also act on Home, so it is consumed here.
        if (event.getAction() == KeyEvent.ACTION_UP) finish();
        return true;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        finish();
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
