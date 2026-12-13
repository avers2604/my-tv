package io.github.avers2604.mytv.connect;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.os.*;
import android.widget.*;
import remote.Remotemessage.RemoteKeyCode;

/** Explicit widget tap launches a visible, non-exported, one-shot control activity. */
public final class RemoteWidgetActivity extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private NativeRemoteSession session;
    private NativeRemoteDialog remote;
    private TextView status;
    private boolean visible,attempted,done;
    private RemoteWidgetTarget target;
    private RemoteWidgetTarget.Action action;
    private int widgetId;
    private final Runnable timeout=()->complete(R.string.widget_failed);
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        // Never repeat a command after configuration change or process recreation.
        if(state!=null){finish();return;}
        widgetId=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        target=RemoteWidgetProvider.target(this,widgetId);
        action=RemoteWidgetTarget.Action.parse(getIntent().getStringExtra("widget_action"));
        if(!RemoteWidgetProvider.owns(this,widgetId)||target==null||action==null||
            !target.matches(getIntent().getStringExtra("nonce"),new NativePairedTv(this).pin(target.address))){
            Toast.makeText(this,R.string.widget_setup_required,Toast.LENGTH_LONG).show();
            finish();return;
        }
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(24*getResources().getDisplayMetrics().density);layout.setPadding(padding,padding,padding,padding);
        TextView title=new TextView(this);title.setText(R.string.widget_title);title.setTextSize(24);layout.addView(title);
        TextView tv=new TextView(this);tv.setText(target.address);layout.addView(tv);
        status=new TextView(this);status.setText(R.string.native_control_connecting);layout.addView(status);
        Button close=new Button(this);close.setText(android.R.string.cancel);close.setOnClickListener(v->finish());layout.addView(close);
        setContentView(layout);
    }
    @Override protected void onResume(){
        super.onResume();
        if(isFinishing()||target==null||attempted)return;
        visible=true;attempted=true;
        if(!valid()){complete(R.string.widget_setup_required);return;}
        if(action==RemoteWidgetTarget.Action.REMOTE){
            status.setText(R.string.widget_remote);
            remote=NativeRemoteDialog.show(this,target.address);return;
        }
        session=new NativeRemoteSession(main,new NativeRemoteSession.Listener(){
            public void state(boolean ready){if(ready)sendOnce();}
            public void ended(){if(visible&&!done)complete(R.string.widget_failed);}
        });
        main.postDelayed(timeout,20000);
        session.start(target.address,target.pin);
    }
    private boolean valid(){
        RemoteWidgetTarget now=RemoteWidgetProvider.target(this,widgetId);
        return RemoteWidgetProvider.owns(this,widgetId)&&now!=null&&now.nonce.equals(target.nonce)&&
            target.matches(now.nonce,new NativePairedTv(this).pin(target.address));
    }
    private boolean sending;
    private void sendOnce(){
        if(!visible||done||sending||session==null)return;
        if(!valid()){complete(R.string.widget_setup_required);return;}
        RemoteKeyCode key=action==RemoteWidgetTarget.Action.UP?RemoteKeyCode.KEYCODE_VOLUME_UP:
            action==RemoteWidgetTarget.Action.DOWN?RemoteKeyCode.KEYCODE_VOLUME_DOWN:RemoteKeyCode.KEYCODE_VOLUME_MUTE;
        NativeRemoteSession current=session;
        if(!current.supports(key)){complete(R.string.pair_unavailable);return;}
        sending=true;main.removeCallbacks(timeout);main.postDelayed(timeout,5000);
        new Thread(()->{
            boolean ok=false;
            try{current.send(key);ok=true;}catch(Exception ignored){}
            final boolean sent=ok;
            main.post(()->{if(visible&&!done&&session==current)complete(sent?R.string.native_control_sent:R.string.native_control_uncertain);});
        },"MyTV-widget-key").start();
    }
    private void complete(int message){
        if(done)return;done=true;main.removeCallbacks(timeout);
        if(session!=null){session.close();session=null;}
        if(status!=null)status.setText(message);
    }
    @Override protected void onPause(){
        visible=false;done=true;main.removeCallbacks(timeout);
        if(session!=null){session.close();session=null;}
        if(remote!=null){remote.close();remote=null;}
        super.onPause();
        if(!isFinishing())finish();
    }
}
