package io.github.avers2604.mytv.connect;

import android.app.*;
import android.os.*;
import android.widget.*;
import android.view.View;
import java.util.*;
import remote.Remotemessage.RemoteKeyCode;

/** Explicit foreground-only native pult. The custom Connect channel remains separate. */
final class NativeRemoteDialog implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private AlertDialog dialog;
    private NativeRemoteSession session;
    private TextView status;
    private boolean closed,busy,ready;
    private final Map<Button,RemoteKeyCode> keys=new LinkedHashMap<>();
    private final Runnable connectDeadline=()->fail(R.string.native_control_failed);
    private NativeRemoteDialog(Activity activity){this.activity=activity;}
    static NativeRemoteDialog show(Activity activity){
        NativeRemoteDialog d=new NativeRemoteDialog(activity);d.choose();return d;
    }
    static NativeRemoteDialog show(Activity activity,String address){
        NativeRemoteDialog d=new NativeRemoteDialog(activity);
        d.open(address,new NativePairedTv(activity).pin(address));return d;
    }
    private void replace(AlertDialog next){
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(x->close());next.show();
    }
    private void choose(){
        NativePairedTv store=new NativePairedTv(activity);
        String[] addresses=store.addresses();
        if(addresses.length==0){
            replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
                .setMessage(R.string.native_control_pair_first).setPositiveButton(android.R.string.ok,null).create());
            return;
        }
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setItems(addresses,(d,w)->{
                if(!closed)open(addresses[w],store.pin(addresses[w]));
            }).setNegativeButton(android.R.string.cancel,null).create());
        // Override list listener: AlertDialog's default auto-dismiss must not close the new dialog.
        dialog.getListView().setOnItemClickListener((parent,view,position,id)->{
            if(!closed)open(addresses[position],store.pin(addresses[position]));
        });
    }
    private void open(String address,String pin){
        if(ConnectIdentity.parse(pin)==null){fail(R.string.native_control_pair_first);return;}
        ScrollView scroll=new ScrollView(activity);
        LinearLayout layout=new LinearLayout(activity);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(12,8,12,8);scroll.addView(layout);
        status=new TextView(activity);status.setText(R.string.native_control_connecting);layout.addView(status);
        row(layout,new int[]{R.string.native_key_back,R.string.native_key_home,R.string.native_key_power},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_BACK,RemoteKeyCode.KEYCODE_HOME,RemoteKeyCode.KEYCODE_POWER});
        row(layout,new int[]{0,R.string.native_key_up,0},
            new RemoteKeyCode[]{null,RemoteKeyCode.KEYCODE_DPAD_UP,null});
        row(layout,new int[]{R.string.native_key_left,R.string.native_key_ok,R.string.native_key_right},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_DPAD_LEFT,RemoteKeyCode.KEYCODE_DPAD_CENTER,RemoteKeyCode.KEYCODE_DPAD_RIGHT});
        row(layout,new int[]{0,R.string.native_key_down,0},
            new RemoteKeyCode[]{null,RemoteKeyCode.KEYCODE_DPAD_DOWN,null});
        row(layout,new int[]{R.string.pair_volume_down,R.string.pair_mute,R.string.pair_volume_up},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_VOLUME_DOWN,RemoteKeyCode.KEYCODE_VOLUME_MUTE,RemoteKeyCode.KEYCODE_VOLUME_UP});
        row(layout,new int[]{R.string.native_key_prev,R.string.native_key_play,R.string.native_key_next},
            new RemoteKeyCode[]{RemoteKeyCode.KEYCODE_MEDIA_PREVIOUS,RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE,RemoteKeyCode.KEYCODE_MEDIA_NEXT});
        replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setView(scroll).setNegativeButton(R.string.pair_disconnect,null).create());
        session=new NativeRemoteSession(main,new NativeRemoteSession.Listener(){
            public void state(boolean state){
                if(closed)return;
                ready=state;
                if(state)main.removeCallbacks(connectDeadline);
                status.setText(state?R.string.native_control_ready:R.string.native_control_connecting);
                update();
            }
            public void ended(){if(!closed)fail(R.string.native_control_failed);}
        });
        main.postDelayed(connectDeadline,20000);
        session.start(address,pin);
    }
    private void row(LinearLayout layout,int[] labels,RemoteKeyCode[] codes){
        LinearLayout row=new LinearLayout(activity);row.setOrientation(LinearLayout.HORIZONTAL);layout.addView(row);
        for(int i=0;i<codes.length;i++){
            RemoteKeyCode key=codes[i];
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1);
            if(key==null){row.addView(new View(activity),params);continue;}
            Button button=new Button(activity);button.setText(labels[i]);button.setEnabled(false);
            button.setOnClickListener(v->send(key));keys.put(button,key);row.addView(button,params);
        }
    }
    private void update(){
        for(Map.Entry<Button,RemoteKeyCode> entry:keys.entrySet())
            entry.getKey().setEnabled(ready&&!busy&&session!=null&&session.supports(entry.getValue()));
    }
    private void send(RemoteKeyCode key){
        if(closed||!ready||busy||session==null||!session.supports(key))return;
        NativeRemoteSession current=session;
        busy=true;update();
        Runnable deadline=current::close;main.postDelayed(deadline,5000);
        new Thread(()->{
            boolean ok=false;
            try{current.send(key);ok=true;}catch(Exception ignored){}
            final boolean sent=ok;
            main.post(()->{
                main.removeCallbacks(deadline);
                if(closed||session!=current)return;
                busy=false;
                if(!sent)fail(R.string.native_control_uncertain);
                else{status.setText(R.string.native_control_sent);update();}
            });
        },"MyTV-native-key").start();
    }
    private void fail(int message){
        main.removeCallbacks(connectDeadline);ready=false;busy=false;
        if(session!=null){session.close();session=null;}
        if(status!=null){status.setText(message);update();}
        else replace(new AlertDialog.Builder(activity).setTitle(R.string.native_control_title)
            .setMessage(message).setPositiveButton(android.R.string.ok,null).create());
    }
    @Override public void close(){
        if(closed)return;closed=true;main.removeCallbacks(connectDeadline);
        if(session!=null){session.close();session=null;}
        if(dialog!=null&&dialog.isShowing()){dialog.setOnDismissListener(null);dialog.dismiss();}
    }
}
