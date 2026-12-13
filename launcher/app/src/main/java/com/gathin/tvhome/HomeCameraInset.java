package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.net.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.*;
import androidx.media3.exoplayer.rtsp.RtspMediaSource;

/** One explicit, visible Home camera. Never an overlay service or a persisted playback request. */
@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
final class HomeCameraInset implements AutoCloseable {
    private final Activity activity;private final FrameLayout root;private final CameraProfile camera;
    private final Runnable dismissed,expand;
    private final Handler main=new Handler(Looper.getMainLooper());
    private LinearLayout panel;private CameraVideoFrame frame;private TextView status;private Button close;
    private ExoPlayer player;private Network network;private ConnectivityManager manager;
    private boolean registered,closed,rendered;
    private final Runnable timeout=()->fail(R.string.camera_preview_timeout);
    private final View.OnLayoutChangeListener resize=(v,l,t,r,b,ol,ot,or,ob)->{
        if(r-l!=or-ol||b-t!=ob-ot)close();
    };
    private final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
        @Override public void onLost(Network n){main.post(()->{if(!closed&&n.equals(network))fail(R.string.camera_preview_network);});}
        @Override public void onAvailable(Network n){check();}
        @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){check();}
        @Override public void onLinkPropertiesChanged(Network n,LinkProperties props){check();}
        private void check(){main.post(()->{
            if(!closed&&network!=null&&!network.equals(CameraReachability.network(activity,camera)))fail(R.string.camera_preview_network);
        });}
    };
    HomeCameraInset(Activity activity,FrameLayout root,CameraProfile camera,Runnable dismissed,Runnable expand){
        this.activity=activity;this.root=root;this.camera=camera;this.dismissed=dismissed;this.expand=expand;
    }
    void show(){
        if(closed||panel!=null)return;
        float density=activity.getResources().getDisplayMetrics().density;
        int[] size=CameraInsetPolicy.size(root.getWidth(),root.getHeight(),density);
        String uri=CameraStreamPolicy.playbackUri(camera);
        network=CameraReachability.network(activity,camera);
        if(size[0]==0||uri==null||network==null){
            fail(size[0]==0?R.string.camera_inset_small:uri==null?R.string.camera_preview_credentials:R.string.camera_preview_network);return;
        }
        try{
            panel=new LinearLayout(activity);panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackgroundColor(0xff141e29);
            int pad=Math.max(1,Math.round(4*density));panel.setPadding(pad,pad,pad,pad);
            TextView title=new TextView(activity);title.setText(camera.name);title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setTextColor(0xfff0f3f8);panel.addView(title);
            frame=new CameraVideoFrame(activity);panel.addView(frame,new LinearLayout.LayoutParams(-1,size[1]));
            status=new TextView(activity);status.setSingleLine(true);status.setTextColor(0xffb5c3d4);
            status.setText(R.string.camera_preview_connecting);panel.addView(status);
            LinearLayout actions=new LinearLayout(activity);actions.setOrientation(LinearLayout.HORIZONTAL);panel.addView(actions);
            Button full=new Button(activity);full.setText(R.string.camera_inset_expand);full.setAllCaps(false);
            actions.addView(full,new LinearLayout.LayoutParams(0,-2,1));
            close=new Button(activity);close.setText(R.string.camera_inset_close);close.setAllCaps(false);
            actions.addView(close,new LinearLayout.LayoutParams(0,-2,1));
            full.setOnClickListener(v->{if(!closed){close();expand.run();}});
            close.setOnClickListener(v->close());
            FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(size[0]+2*pad,-2,Gravity.END|Gravity.CENTER_VERTICAL);
            position.setMarginEnd(Math.round(16*density));
            root.addView(panel,position);root.addOnLayoutChangeListener(resize);
            panel.bringToFront();close.requestFocus();
            manager=activity.getSystemService(ConnectivityManager.class);
            manager.registerDefaultNetworkCallback(callback);registered=true;
            ExoPlayer current=new ExoPlayer.Builder(activity)
                .setLoadControl(new DefaultLoadControl.Builder().setBufferDurationsMs(1000,5000,500,1000).build()).build();
            player=current;current.setVideoSurfaceView(frame.surface);current.setVolume(0f);
            current.setTrackSelectionParameters(current.getTrackSelectionParameters().buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,true).setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true).build());
            current.addListener(new Player.Listener(){
                @Override public void onRenderedFirstFrame(){
                    if(closed||player!=current)return;
                    rendered=true;main.removeCallbacks(timeout);status.setText(R.string.camera_preview_live);
                }
                @Override public void onVideoSizeChanged(VideoSize size){
                    if(!closed&&player==current)frame.videoSize(size.width,size.height,size.pixelWidthHeightRatio);
                }
                @Override public void onPlaybackStateChanged(int state){
                    if(closed||player!=current)return;
                    if(state==Player.STATE_ENDED){fail(R.string.camera_preview_failed);return;}
                    if(rendered&&state==Player.STATE_BUFFERING){
                        status.setText(R.string.camera_preview_connecting);main.removeCallbacks(timeout);main.postDelayed(timeout,12000);
                    }else if(rendered&&state==Player.STATE_READY){
                        main.removeCallbacks(timeout);status.setText(R.string.camera_preview_live);
                    }
                }
                @Override public void onPlayerError(PlaybackException error){if(!closed&&player==current)fail(R.string.camera_preview_failed);}
            });
            RtspMediaSource source=new RtspMediaSource.Factory().setForceUseRtpTcp(true).setTimeoutMs(8000)
                .setDebugLoggingEnabled(false).setSocketFactory(new CameraSocketFactory(activity,network,camera))
                .createMediaSource(MediaItem.fromUri(uri));
            current.setMediaSource(source);main.postDelayed(timeout,15000);current.prepare();current.play();
        }catch(RuntimeException failure){fail(R.string.camera_preview_failed);}
    }
    private void fail(int message){
        if(closed)return;
        close();if(!activity.isFinishing())Toast.makeText(activity,message,Toast.LENGTH_SHORT).show();
    }
    @Override public void close(){
        if(closed)return;closed=true;main.removeCallbacks(timeout);
        if(registered){try{manager.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}registered=false;}
        ExoPlayer old=player;player=null;network=null;
        if(old!=null){
            if(frame!=null)try{old.clearVideoSurfaceView(frame.surface);}catch(RuntimeException ignored){}
            try{old.release();}catch(RuntimeException ignored){}
        }
        root.removeOnLayoutChangeListener(resize);
        if(panel!=null){root.removeView(panel);panel=null;}
        frame=null;dismissed.run();
    }
}
