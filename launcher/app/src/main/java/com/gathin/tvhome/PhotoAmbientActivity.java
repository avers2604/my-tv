package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Session-only photo collection. No automatic start, persistent URI grant or background playback. */
public final class PhotoAmbientActivity extends Activity {
    private static final int PICK_FOLDER=703;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Runnable advance=this::loadNext;
    private Uri tree;
    private FrameLayout root;
    private ImageView image;
    private DisplayManager displays;
    private boolean resumed,running,busy,destroyed,lite;
    private int width,height,index;
    private volatile int generation;
    private List<PhotoFolder.Entry> entries;
    private final DisplayManager.DisplayListener displayListener=new DisplayManager.DisplayListener(){
        public void onDisplayAdded(int id){}
        public void onDisplayRemoved(int id){sync();}
        public void onDisplayChanged(int id){sync();}
    };
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(LauncherLocale.wrap(base));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        root=new FrameLayout(this);root.setBackgroundColor(0xff000000);
        image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(image,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE);
        lite=PerformanceMode.isLite(this);
        int[] target=PerformancePolicy.wallpaperTarget(getResources().getDisplayMetrics().widthPixels,getResources().getDisplayMetrics().heightPixels,lite);
        width=Math.min(3840,target[0]);height=Math.min(2160,target[1]);
        displays=getSystemService(DisplayManager.class);
        if(displays!=null)displays.registerDisplayListener(displayListener,handler);
        if(state==null){
            try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),PICK_FOLDER);}
            catch(ActivityNotFoundException|SecurityException e){unavailable();}
        }else{
            String saved=state.getString("photo_tree");
            if(saved!=null)tree=Uri.parse(saved);
        }
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(tree!=null)state.putString("photo_tree",tree.toString());
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK_FOLDER)return;
        if(result!=RESULT_OK||data==null||data.getData()==null){finish();return;}
        tree=data.getData();sync();
    }
    @Override protected void onResume(){super.onResume();resumed=true;sync();}
    @Override protected void onPause(){
        resumed=false;sync();super.onPause();
        if(tree!=null)finish();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);sync();}
    private void sync(){
        if(destroyed||root==null)return;
        Display display=getDisplay();
        boolean next=tree!=null&&resumed&&!isFinishing()&&hasWindowFocus()&&display!=null&&display.getState()==Display.STATE_ON;
        if(next==running)return;
        running=next;generation++;handler.removeCallbacks(advance);
        if(running)loadNext();
        else{image.setImageDrawable(null);root.setBackgroundColor(0xff000000);}
    }
    private void loadNext(){
        if(!running||busy||destroyed||isFinishing())return;
        busy=true;
        final int token=generation,from=index;
        final Uri selected=tree;
        final List<PhotoFolder.Entry> existing=entries==null?null:new ArrayList<>(entries);
        worker.execute(()->{
            List<PhotoFolder.Entry> list=existing;
            PhotoFolder.Picture picture=null;
            int next=from;
            try{
                if(list==null)list=PhotoFolder.list(getApplicationContext(),selected);
                while(!list.isEmpty()&&generation==token&&!Thread.currentThread().isInterrupted()){
                    next=Math.floorMod(next,list.size());
                    picture=PhotoFolder.decode(getContentResolver(),list.get(next),width,height,lite);
                    if(picture!=null){next=(next+1)%list.size();break;}
                    list.remove(next);
                }
            }catch(RuntimeException|OutOfMemoryError ignored){}
            final List<PhotoFolder.Entry> resultList=list;
            final PhotoFolder.Picture result=picture;
            final int resultIndex=next;
            handler.post(()->{
                busy=false;
                if(destroyed||isFinishing()||!running||generation!=token){
                    if(result!=null)result.bitmap.recycle();
                    if(running&&!destroyed&&!isFinishing())loadNext();
                    return;
                }
                entries=resultList;index=resultIndex;
                if(result==null){unavailable();return;}
                root.setBackgroundColor(result.background);
                image.setImageBitmap(result.bitmap);
                // Old displayed bitmaps are reclaimed by Android after render references are released.
                handler.postDelayed(advance,PhotoPolicy.SLIDE_MS);
            });
        });
    }
    private void unavailable(){Toast.makeText(this,R.string.ambient_photos_unavailable,Toast.LENGTH_LONG).show();finish();}
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(event.getAction()==KeyEvent.ACTION_UP)finish();
        return true;
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent event){finish();return true;}
    @Override protected void onDestroy(){
        destroyed=true;running=false;generation++;handler.removeCallbacks(advance);
        if(displays!=null)displays.unregisterDisplayListener(displayListener);
        worker.shutdownNow();if(image!=null)image.setImageDrawable(null);super.onDestroy();
    }
}
