package io.github.avers2604.mytv.connect;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.*;
import android.bluetooth.*;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Explicit foreground-only Bluetooth Classic HID session, limited to a chosen bonded host. */
@TargetApi(28)
@SuppressLint("MissingPermission")
final class HidRemoteDialog implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final BluetoothAdapter adapter;
    private BluetoothDevice selected;
    private BluetoothHidDevice hid;
    private AlertDialog dialog;
    private TextView status;
    private final List<Button> buttons=new ArrayList<>();
    private boolean closed,registered,connected,reportMode=true,registerRequested;
    private HidRemoteReports.Key pending;
    private final Runnable timeout=()->fail(R.string.hid_failed);
    private final Runnable release=()->releaseKey(true);
    private HidRemoteDialog(Activity activity){
        this.activity=activity;
        BluetoothManager manager=activity.getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
    }
    static HidRemoteDialog show(Activity activity){
        HidRemoteDialog d=new HidRemoteDialog(activity);d.choose();return d;
    }
    private void replace(AlertDialog next){
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(x->close());next.show();
    }
    private void message(int message){
        replace(new AlertDialog.Builder(activity).setTitle(R.string.hid_title)
            .setMessage(message).setPositiveButton(android.R.string.ok,null).create());
    }
    private void choose(){
        try{
            if(adapter==null||!adapter.isEnabled()){message(R.string.hid_enable);return;}
            List<BluetoothDevice> devices=new ArrayList<>(adapter.getBondedDevices());
            if(devices.isEmpty()){message(R.string.hid_pair_first);return;}
            devices.sort(Comparator.comparing(BluetoothDevice::getAddress));
            if(devices.size()>64)devices=new ArrayList<>(devices.subList(0,64));
            final List<BluetoothDevice> options=devices;
            String[] rows=new String[options.size()];
            for(int i=0;i<rows.length;i++){
                BluetoothDevice device=options.get(i);
                String name=device.getName();
                if(name==null||name.trim().isEmpty())name=activity.getString(R.string.hid_unknown);
                name=name.replaceAll("[\\p{C}\\p{Zl}\\p{Zp}]"," ");
                if(name.length()>80)name=name.substring(0,80);
                rows[i]=name+"\n"+device.getAddress();
            }
            replace(new AlertDialog.Builder(activity).setTitle(R.string.hid_choose)
                .setItems(rows,null).setNegativeButton(android.R.string.cancel,null).create());
            dialog.getListView().setOnItemClickListener((parent,view,position,id)->connect(options.get(position)));
        }catch(RuntimeException unavailable){message(R.string.hid_failed);}
    }
    private final BluetoothProfile.ServiceListener profileListener=new BluetoothProfile.ServiceListener(){
        public void onServiceConnected(int profile,BluetoothProfile proxy){
            main.post(()->{
                if(profile!=BluetoothProfile.HID_DEVICE||!(proxy instanceof BluetoothHidDevice))return;
                BluetoothHidDevice device=(BluetoothHidDevice)proxy;
                if(closed){try{adapter.closeProfileProxy(profile,device);}catch(RuntimeException ignored){}return;}
                hid=device;
                try{
                    BluetoothHidDeviceAppSdpSettings sdp=new BluetoothHidDeviceAppSdpSettings(
                        "My TV Connect","TV keyboard and media remote","My TV",
                        BluetoothHidDevice.SUBCLASS1_NONE,HidRemoteReports.descriptor());
                    registerRequested=hid.registerApp(sdp,null,null,activity.getMainExecutor(),callback);
                    if(!registerRequested)fail(R.string.hid_failed);
                }catch(RuntimeException unavailable){fail(R.string.hid_failed);}
            });
        }
        public void onServiceDisconnected(int profile){
            main.post(()->{if(!closed&&profile==BluetoothProfile.HID_DEVICE)fail(R.string.hid_failed);});
        }
    };
    private final BluetoothHidDevice.Callback callback=new BluetoothHidDevice.Callback(){
        @Override public void onAppStatusChanged(BluetoothDevice plugged,boolean isRegistered){
            if(closed)return;
            registered=isRegistered;
            if(!registered){fail(R.string.hid_failed);return;}
            try{
                if(selected==null||selected.getBondState()!=BluetoothDevice.BOND_BONDED){fail(R.string.hid_pair_first);return;}
                if(plugged!=null&&!selected.equals(plugged))hid.disconnect(plugged);
                if(hid.getConnectionState(selected)==BluetoothProfile.STATE_CONNECTED)ready();
                else if(!hid.connect(selected))fail(R.string.hid_failed);
            }catch(RuntimeException unavailable){fail(R.string.hid_failed);}
        }
        @Override public void onConnectionStateChanged(BluetoothDevice device,int state){
            if(closed)return;
            if(!device.equals(selected)){
                if(state==BluetoothProfile.STATE_CONNECTED)try{hid.disconnect(device);}catch(RuntimeException ignored){}
                return;
            }
            if(state==BluetoothProfile.STATE_CONNECTED)ready();
            else if(state==BluetoothProfile.STATE_DISCONNECTED)fail(R.string.hid_failed);
        }
        @Override public void onSetProtocol(BluetoothDevice device,byte protocol){
            if(closed||!device.equals(selected))return;
            reportMode=protocol==BluetoothHidDevice.PROTOCOL_REPORT_MODE;
            if(!reportMode){fail(R.string.hid_report_only);}
        }
        @Override public void onGetReport(BluetoothDevice device,byte type,byte id,int size){
            if(closed||!device.equals(selected)||hid==null)return;
            try{
                byte[] data=type==BluetoothHidDevice.REPORT_TYPE_INPUT?HidRemoteReports.neutral(id):null;
                if(data!=null&&(size==0||size>=data.length)){
                    if(pending!=null&&pending.id==id)data=pending.press();
                    hid.replyReport(device,type,id,data);
                }else hid.reportError(device,BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ);
            }catch(RuntimeException ignored){}
        }
        @Override public void onSetReport(BluetoothDevice device,byte type,byte id,byte[] data){
            if(!closed&&device.equals(selected)&&hid!=null)
                try{hid.reportError(device,BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ);}catch(RuntimeException ignored){}
        }
        @Override public void onVirtualCableUnplug(BluetoothDevice device){
            if(!closed&&device.equals(selected))fail(R.string.hid_failed);
        }
    };
    private void connect(BluetoothDevice device){
        if(closed||selected!=null)return;
        selected=device;
        LinearLayout layout=new LinearLayout(activity);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16,12,16,12);
        status=new TextView(activity);status.setText(R.string.hid_connecting);layout.addView(status);
        row(layout,new int[]{R.string.native_key_back,R.string.native_key_home},
            new HidRemoteReports.Key[]{HidRemoteReports.Key.BACK,HidRemoteReports.Key.HOME});
        row(layout,new int[]{0,R.string.native_key_up,0},new HidRemoteReports.Key[]{null,HidRemoteReports.Key.UP,null});
        row(layout,new int[]{R.string.native_key_left,R.string.native_key_ok,R.string.native_key_right},
            new HidRemoteReports.Key[]{HidRemoteReports.Key.LEFT,HidRemoteReports.Key.OK,HidRemoteReports.Key.RIGHT});
        row(layout,new int[]{0,R.string.native_key_down,0},new HidRemoteReports.Key[]{null,HidRemoteReports.Key.DOWN,null});
        row(layout,new int[]{R.string.pair_volume_down,R.string.pair_mute,R.string.pair_volume_up},
            new HidRemoteReports.Key[]{HidRemoteReports.Key.VOL_DOWN,HidRemoteReports.Key.MUTE,HidRemoteReports.Key.VOL_UP});
        row(layout,new int[]{R.string.native_key_prev,R.string.native_key_play,R.string.native_key_next},
            new HidRemoteReports.Key[]{HidRemoteReports.Key.PREVIOUS,HidRemoteReports.Key.PLAY_PAUSE,HidRemoteReports.Key.NEXT});
        ScrollView scroll=new ScrollView(activity);scroll.addView(layout);
        replace(new AlertDialog.Builder(activity).setTitle(R.string.hid_title).setView(scroll)
            .setNegativeButton(R.string.pair_disconnect,null).create());
        main.postDelayed(timeout,20000);
        try{
            if(!adapter.getProfileProxy(activity,profileListener,BluetoothProfile.HID_DEVICE))fail(R.string.hid_failed);
        }catch(RuntimeException unavailable){fail(R.string.hid_failed);}
    }
    private void row(LinearLayout parent,int[] labels,HidRemoteReports.Key[] keys){
        LinearLayout row=new LinearLayout(activity);row.setOrientation(LinearLayout.HORIZONTAL);parent.addView(row);
        for(int i=0;i<keys.length;i++){
            HidRemoteReports.Key key=keys[i];
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1);
            if(key==null){row.addView(new View(activity),params);continue;}
            Button button=new Button(activity);button.setText(labels[i]);button.setEnabled(false);
            button.setOnClickListener(v->send(key));buttons.add(button);row.addView(button,params);
        }
    }
    private void ready(){
        if(closed||!registered||!reportMode)return;
        connected=true;main.removeCallbacks(timeout);status.setText(R.string.hid_ready);update();
    }
    private void update(){for(Button button:buttons)button.setEnabled(!closed&&connected&&pending==null);}
    private void send(HidRemoteReports.Key key){
        if(closed||!connected||pending!=null||hid==null)return;
        try{
            if(selected.getBondState()!=BluetoothDevice.BOND_BONDED){fail(R.string.hid_failed);return;}
            pending=key;update();
            if(!hid.sendReport(selected,key.id,key.press())){fail(R.string.hid_failed);return;}
            main.postDelayed(release,60);
        }catch(RuntimeException unavailable){fail(R.string.hid_failed);}
    }
    private void releaseKey(boolean feedback){
        main.removeCallbacks(release);
        HidRemoteReports.Key key=pending;pending=null;
        if(key==null||hid==null||selected==null)return;
        boolean sent=false;
        try{sent=hid.sendReport(selected,key.id,HidRemoteReports.neutral(key.id));}catch(RuntimeException ignored){}
        if(feedback&&!closed){
            if(!sent){fail(R.string.hid_failed);return;}
            status.setText(R.string.hid_sent);update();
        }
    }
    private void fail(int message){
        if(closed)return;
        shutdown();
        if(status!=null)status.setText(message);
        else{android.widget.Toast.makeText(activity,message,android.widget.Toast.LENGTH_LONG).show();}
    }
    private void shutdown(){
        closed=true;main.removeCallbacks(timeout);releaseKey(false);connected=false;update();
        BluetoothHidDevice device=hid;hid=null;
        if(device!=null){
            try{if(selected!=null)device.disconnect(selected);}catch(RuntimeException ignored){}
            try{if(registerRequested)device.unregisterApp();}catch(RuntimeException ignored){}
            try{adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE,device);}catch(RuntimeException ignored){}
        }
    }
    @Override public void close(){
        if(!closed)shutdown();
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();dialog=null;}
    }
}
