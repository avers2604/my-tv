package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.View;
import androidx.metrics.performance.JankStats;

/** Explicit next-Home measurement; all lifecycle methods run on UI thread, no network or disk. */
final class HomeFrameProbe {
    private static long armedUntil;
    static Report last;
    private static final long SESSION_MS=30_000L;
    static void arm(){armedUntil=SystemClock.elapsedRealtime()+120_000L;last=null;}
    private final Handler main=new Handler(Looper.getMainLooper());
    private JankStats tracker;
    private HomeFrameStats stats;
    private DisplayManager displays;
    private long started;
    private int displayId=-1;
    private boolean lite;
    private final Runnable timeout=this::stop;
    private final DisplayManager.DisplayListener listener=new DisplayManager.DisplayListener(){
        public void onDisplayAdded(int id){}
        public void onDisplayRemoved(int id){if(id==displayId)stop();}
        public void onDisplayChanged(int id){
            if(id!=displayId||displays==null)return;
            Display display=displays.getDisplay(id);
            if(display==null||display.getState()!=Display.STATE_ON)stop();
        }
    };
    void sync(Activity activity,boolean visible){
        View decor=activity.getWindow().getDecorView();
        Display display=activity.getDisplay();
        boolean allowed=visible&&activity.hasWindowFocus()&&decor.isAttachedToWindow()
            &&decor.getWindowVisibility()==View.VISIBLE&&display!=null&&display.getState()==Display.STATE_ON;
        if(!allowed){stop();return;}
        if(tracker!=null||armedUntil==0)return;
        long deadline=armedUntil;armedUntil=0;
        if(SystemClock.elapsedRealtime()>deadline)return;
        lite=PerformanceMode.isLite(activity);
        if(!decor.isHardwareAccelerated()){
            last=new Report(null,0,lite);return;
        }
        final HomeFrameStats accumulator=new HomeFrameStats();
        started=SystemClock.elapsedRealtime();
        stats=accumulator;
        try{
            tracker=JankStats.createAndTrack(activity.getWindow(),frame->
                accumulator.record(frame.getFrameDurationUiNanos(),frame.isJank()));
            displays=activity.getSystemService(DisplayManager.class);
            displayId=display.getDisplayId();
            if(displays!=null)displays.registerDisplayListener(listener,main);
            main.postDelayed(timeout,SESSION_MS);
        }catch(RuntimeException|LinkageError failure){
            stop();
            last=new Report(null,0,lite);
        }
    }
    void stop(){
        main.removeCallbacks(timeout);
        if(tracker==null&&stats==null)return;
        HomeFrameStats.Result result=stats==null?null:stats.finish();
        stats=null;
        if(tracker!=null){
            try{tracker.setTrackingEnabled(false);}catch(RuntimeException|LinkageError ignored){}
            tracker=null;
        }
        if(displays!=null){
            try{displays.unregisterDisplayListener(listener);}catch(RuntimeException ignored){}
            displays=null;
        }
        displayId=-1;
        last=new Report(result,Math.max(0,SystemClock.elapsedRealtime()-started),lite);
    }
    static final class Report {
        final HomeFrameStats.Result result;
        final long elapsedMs;
        final boolean lite;
        Report(HomeFrameStats.Result result,long elapsedMs,boolean lite){
            this.result=result;this.elapsedMs=elapsedMs;this.lite=lite;
        }
    }
}
