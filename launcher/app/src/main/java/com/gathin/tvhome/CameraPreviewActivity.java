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

/** Camera-only foreground preview, one muted RTSP/TCP stream. No TV/HDMI capture. */
@androidx.annotation.OptIn(markerClass=androidx.media3.common.util.UnstableApi.class)
public final class CameraPreviewActivity extends Activity {
    static final String EXTRA_ID="camera_id";
    private final Handler main=new Handler(Looper.getMainLooper());
    private ExoPlayer player;
    private SurfaceView surface;
    private TextView status;
    private Button retry,pip;
    private CameraPtzDialog ptz;
    private TextView title;
    private LinearLayout layout,buttons;
    private int pad;
    private boolean pipRequested;
    private CameraProfile camera;
    private ConnectivityManager manager;
    private Network network;
    private boolean started,registered,rendered;
    private final Runnable timeout=()->stopWith(R.string.camera_preview_timeout);
    private final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
        @Override public void onLost(Network n){main.post(()->{if(started&&network!=null&&network.equals(n))stopWith(R.string.camera_preview_network);});}
        @Override public void onAvailable(Network n){check();}
        @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){check();}
        @Override public void onLinkPropertiesChanged(Network n,LinkProperties props){check();}
        private void check(){main.post(()->{
            if(started&&network!=null&&!network.equals(CameraReachability.network(CameraPreviewActivity.this,camera)))
                stopWith(R.string.camera_preview_network);
        });}
    };
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(LauncherLocale.wrap(base));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        camera=new CameraVault(this).read(getIntent().getStringExtra(EXTRA_ID));
        if(camera==null){finish();return;}
        layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setBackgroundColor(0xff101720);
        pad=Math.round(12*getResources().getDisplayMetrics().density);layout.setPadding(pad,pad,pad,pad);
        title=new TextView(this);title.setText(camera.name);title.setTextSize(22);layout.addView(title);
        surface=new SurfaceView(this);surface.setSecure(true);layout.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this);status.setText(R.string.camera_preview_connecting);layout.addView(status);
        buttons=new LinearLayout(this);buttons.setOrientation(LinearLayout.HORIZONTAL);layout.addView(buttons);
        retry=new Button(this);retry.setText(R.string.camera_preview_retry);retry.setEnabled(false);retry.setOnClickListener(v->open());
        buttons.addView(retry);
        if(camera.hasOnvif()){
            Button control=new Button(this);control.setText(R.string.camera_ptz);buttons.addView(control);
            control.setOnClickListener(v->{if(!started||isInPictureInPictureMode())return;if(ptz!=null)ptz.close();ptz=new CameraPtzDialog(this,camera);ptz.show();});
        }
        if(Build.VERSION.SDK_INT>=34&&getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)){
            pip=new Button(this);pip.setText(R.string.camera_pip);pip.setEnabled(false);buttons.addView(pip);pip.setOnClickListener(v->enterPip());
        }
        Button close=new Button(this);close.setText(android.R.string.cancel);close.setOnClickListener(v->finish());buttons.addView(close);
        setContentView(layout);close.requestFocus();
    }
    @Override protected void onStart(){
        super.onStart();started=true;
        if(camera!=null&&!isFinishing())open();
    }
    private void open(){
        if(!started||camera==null||player!=null)return;
        String uri=CameraStreamPolicy.playbackUri(camera);
        network=CameraReachability.network(this,camera);
        if(uri==null||network==null){stopWith(uri==null?R.string.camera_preview_credentials:R.string.camera_preview_network);return;}
        retry.setEnabled(false);rendered=false;status.setText(R.string.camera_preview_connecting);
        try{
            manager=getSystemService(ConnectivityManager.class);
            manager.registerDefaultNetworkCallback(callback);registered=true;
            ExoPlayer current=new ExoPlayer.Builder(this)
                .setLoadControl(new DefaultLoadControl.Builder().setBufferDurationsMs(1000,5000,500,1000).build())
                .build();
            player=current;current.setVideoSurfaceView(surface);
            current.setVolume(0f);
            current.setTrackSelectionParameters(current.getTrackSelectionParameters().buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,true).setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true).build());
            current.addListener(new Player.Listener(){
                @Override public void onRenderedFirstFrame(){
                    if(player!=current||!started)return;
                    rendered=true;main.removeCallbacks(timeout);status.setText(R.string.camera_preview_live);if(pip!=null)pip.setEnabled(true);
                }
                @Override public void onPlaybackStateChanged(int state){
                    if(player!=current||!started)return;
                    if(state==Player.STATE_ENDED){stopWith(R.string.camera_preview_failed);return;}
                    if(state==Player.STATE_BUFFERING&&rendered){
                        status.setText(R.string.camera_preview_connecting);main.removeCallbacks(timeout);main.postDelayed(timeout,12000);
                    }else if(state==Player.STATE_READY&&rendered){
                        main.removeCallbacks(timeout);status.setText(R.string.camera_preview_live);
                    }
                }
                @Override public void onPlayerError(PlaybackException error){
                    if(player==current)stopWith(R.string.camera_preview_failed);
                }
            });
            RtspMediaSource source=new RtspMediaSource.Factory().setForceUseRtpTcp(true)
                .setTimeoutMs(8000).setDebugLoggingEnabled(false)
                .setSocketFactory(new CameraSocketFactory(this,network,camera))
                .createMediaSource(MediaItem.fromUri(uri));
            current.setMediaSource(source);main.postDelayed(timeout,15000);
            current.prepare();current.play();
        }catch(RuntimeException failure){stopWith(R.string.camera_preview_failed);}
    }
    private void stopWith(int message){
        release();if(status!=null)status.setText(message);if(retry!=null)retry.setEnabled(started);if(pip!=null)pip.setEnabled(false);
        if(isInPictureInPictureMode())finish();
    }
    private void release(){
        main.removeCallbacks(timeout);network=null;rendered=false;
        if(registered){try{manager.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}registered=false;}
        ExoPlayer old=player;player=null;
        if(old!=null){try{old.clearVideoSurfaceView(surface);}catch(RuntimeException ignored){}try{old.release();}catch(RuntimeException ignored){}}
    }
    private void enterPip(){
        if(Build.VERSION.SDK_INT<34||!started||!rendered||player==null||pipRequested||isInPictureInPictureMode())return;
        if(ptz!=null){ptz.close();ptz=null;}
        try{
            androidx.media3.common.VideoSize size=player.getVideoSize();
            android.util.Rational ratio=new android.util.Rational(16,9);
            if(size.width>0&&size.height>0){
                double aspect=(double)size.width/size.height;
                if(aspect>=1/2.39&&aspect<=2.39)ratio=new android.util.Rational(size.width,size.height);
            }
            pipRequested=true;
            boolean entered=enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder()
                .setAspectRatio(ratio).setAutoEnterEnabled(false).setTitle(camera.name)
                .setSubtitle(getString(R.string.camera_title)).build());
            if(!entered){pipRequested=false;status.setText(R.string.camera_pip_unavailable);}
        }catch(RuntimeException denied){pipRequested=false;status.setText(R.string.camera_pip_unavailable);}
    }
    @Override public void onPictureInPictureModeChanged(boolean inPip,android.content.res.Configuration config){
        super.onPictureInPictureModeChanged(inPip,config);pipRequested=false;
        if(layout==null)return;
        title.setVisibility(inPip?View.GONE:View.VISIBLE);status.setVisibility(inPip?View.GONE:View.VISIBLE);
        buttons.setVisibility(inPip?View.GONE:View.VISIBLE);layout.setPadding(inPip?0:pad,inPip?0:pad,inPip?0:pad,inPip?0:pad);
        if(ptz!=null){ptz.close();ptz=null;}
    }
    @Override protected void onPause(){
        if(ptz!=null){ptz.close();ptz=null;}
        super.onPause();
    }
    @Override protected void onStop(){started=false;release();super.onStop();if(!isFinishing())finish();}
}
