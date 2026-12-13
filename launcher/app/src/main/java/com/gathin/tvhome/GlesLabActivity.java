package com.gathin.tvhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.hardware.display.DisplayManager;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Manual experimental scene, deliberately separate from Home and the established Ambient catalog. */
public final class GlesLabActivity extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private TextView label;
    private GLSurfaceView gl;
    private GlesAbstractRenderer renderer;
    private CanvasScene canvas;
    private DisplayManager displays;
    private boolean resumed,running,weak,preferGl=true,glFailed,canGl,motion;
    private int advertised,epoch,okDown=-1;
    private float phase;
    private long last;
    private final DisplayManager.DisplayListener displayListener=new DisplayManager.DisplayListener(){
        public void onDisplayAdded(int id){}
        public void onDisplayRemoved(int id){sync();}
        public void onDisplayChanged(int id){sync();}
    };
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(!running)return;
            long now=SystemClock.uptimeMillis();
            phase=GlesLabPolicy.phase(phase,now-last);last=now;
            drawFrame();
            main.postDelayed(this,weak?66:33);
        }
    };
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(LauncherLocale.wrap(base));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        weak=PerformanceMode.isLite(this);
        motion=Config.load(this).liveSceneMotion;
        ActivityManager am=getSystemService(ActivityManager.class);
        advertised=am==null||am.getDeviceConfigurationInfo()==null?0:am.getDeviceConfigurationInfo().reqGlEsVersion;
        if(state!=null){preferGl=state.getBoolean("gl",true);glFailed=state.getBoolean("failed");phase=state.getFloat("phase");}
        root=new FrameLayout(this);root.setBackgroundColor(0xff091021);
        label=new TextView(this);label.setTextColor(0xffffffff);label.setTextSize(15);
        label.setBackgroundColor(0xcc101827);label.setPadding(20,12,20,12);
        label.setText(R.string.gles_lab_hint);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        root.addView(label,lp);
        setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE);
        displays=getSystemService(DisplayManager.class);
        if(displays!=null)displays.registerDisplayListener(displayListener,main);
    }
    @Override protected void onResume(){super.onResume();resumed=true;sync();}
    @Override protected void onPause(){resumed=false;okDown=-1;sync();super.onPause();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(!focus)okDown=-1;sync();}
    private void sync(){
        if(root==null)return;
        Display display=getDisplay();
        boolean next=AmbientLifecycle.running(resumed&&!isFinishing(),root.isAttachedToWindow(),
            root.getWindowVisibility()==View.VISIBLE,hasWindowFocus(),root.isShown(),
            display!=null&&display.getState()==Display.STATE_ON);
        if(next==running)return;
        running=next;
        if(running)startScene();else stopScene();
    }
    private void startScene(){
        last=SystemClock.uptimeMillis();
        canGl=GlesLabPolicy.eligible(advertised,weak,root.isHardwareAccelerated());
        if(preferGl&&canGl&&!glFailed){
            try{
                final int token=++epoch;
                GLSurfaceView view=new GLSurfaceView(this);
                view.setEGLContextClientVersion(2);
                // No preserved context on pause; no background GL surface.
                view.setPreserveEGLContextOnPause(false);
                GlesAbstractRenderer engine=new GlesAbstractRenderer(new GlesAbstractRenderer.Listener(){
                    public void ready(String driver,int w,int h){
                        main.post(()->{if(running&&epoch==token&&gl!=null)
                            label.setText(getString(R.string.gles_lab_driver,driver,w,h)+"\n"+getString(R.string.gles_lab_hint));});
                    }
                    public void failed(){main.post(()->{
                        if(!running||epoch!=token)return;
                        glFailed=true;stopScene();startScene();
                    });}
                });
                engine.phase(phase);
                view.setRenderer(engine);
                view.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
                int[] size=GlesLabPolicy.size(root.getWidth()>0?root.getWidth():getResources().getDisplayMetrics().widthPixels,
                    root.getHeight()>0?root.getHeight():getResources().getDisplayMetrics().heightPixels);
                view.getHolder().setFixedSize(size[0],size[1]);
                gl=view;renderer=engine;
                root.addView(view,0,new FrameLayout.LayoutParams(-1,-1));
                label.setText(getString(R.string.gles_lab_start)+"\n"+getString(R.string.gles_lab_hint));
            }catch(RuntimeException|LinkageError failure){
                glFailed=true;stopScene();
            }
        }
        if(gl==null){
            canvas=new CanvasScene(this,weak);
            root.addView(canvas,0,new FrameLayout.LayoutParams(-1,-1));
            label.setText(getString(glFailed?R.string.gles_lab_failed:canGl?R.string.gles_lab_canvas:R.string.gles_lab_unsupported)
                +"\n"+getString(R.string.gles_lab_hint));
        }
        drawFrame();
        if(motion)main.postDelayed(tick,weak?66:33);
    }
    private void drawFrame(){
        if(renderer!=null&&gl!=null){renderer.phase(phase);gl.requestRender();}
        if(canvas!=null)canvas.invalidate();
    }
    private void stopScene(){
        epoch++;
        main.removeCallbacks(tick);
        if(gl!=null){
            GLSurfaceView old=gl;gl=null;renderer=null;
            // Detaching stops its GL thread; onPause also releases the EGL context.
            old.onPause();root.removeView(old);
        }
        if(canvas!=null){root.removeView(canvas);canvas=null;}
    }
    private final class CanvasScene extends View{
        private final ArtisticScenes art;
        CanvasScene(Context context,boolean weak){super(context);art=new ArtisticScenes(weak);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            if(!running||getWidth()<=0||getHeight()<=0)return;
            int saved=c.save();c.scale(getWidth(),getHeight());
            art.abstractScene(c,phase);c.restoreToCount(saved);
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER){
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)okDown=key;
            if(event.getAction()==KeyEvent.ACTION_UP){
                if(AmbientLifecycle.applyKey(okDown,key,event.isCanceled())&&running&&canGl&&!glFailed){
                    preferGl=!preferGl;stopScene();startScene();
                }
                okDown=-1;
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putBoolean("gl",preferGl);state.putBoolean("failed",glFailed);state.putFloat("phase",phase);
    }
    @Override protected void onDestroy(){
        resumed=false;running=false;stopScene();
        if(displays!=null)displays.unregisterDisplayListener(displayListener);
        super.onDestroy();
    }
}
