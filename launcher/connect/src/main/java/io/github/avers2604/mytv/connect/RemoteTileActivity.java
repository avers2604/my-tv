package io.github.avers2604.mytv.connect;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.service.quicksettings.TileService;
import android.widget.*;

/** Visible, non-exported tile target and explicit settings screen. */
public final class RemoteTileActivity extends Activity {
    static final String CONFIGURE="configure_tile";
    private NativeRemoteDialog remote;
    private AlertDialog choice;
    private boolean opened,configuration;
    private TextView status;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){finish();return;}
        configuration=getIntent().getBooleanExtra(CONFIGURE,false);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        int padding=Math.round(24*getResources().getDisplayMetrics().density);
        layout.setPadding(padding,padding,padding,padding);
        TextView title=new TextView(this);title.setText(R.string.tile_title);title.setTextSize(24);layout.addView(title);
        status=new TextView(this);status.setText(R.string.tile_help);layout.addView(status);
        Button change=new Button(this);change.setText(R.string.tile_choose);change.setOnClickListener(v->choose());layout.addView(change);
        Button finish=new Button(this);finish.setText(android.R.string.cancel);finish.setOnClickListener(v->finish());layout.addView(finish);
        setContentView(layout);
    }
    private boolean unlocked(){
        KeyguardManager manager=getSystemService(KeyguardManager.class);
        return manager!=null&&!manager.isKeyguardLocked()&&!manager.isDeviceLocked();
    }
    @Override protected void onResume(){
        super.onResume();
        if(isFinishing()||opened)return;
        if(!unlocked()){finish();return;}
        opened=true;
        RemoteWidgetTarget target=new RemoteTileStore(this).selected();
        if(configuration||target==null)choose();else open(target);
    }
    private void choose(){
        if(isFinishing()||!unlocked())return;
        if(remote!=null){remote.close();remote=null;}
        if(choice!=null)choice.dismiss();
        String[] addresses=new NativePairedTv(this).addresses();
        if(addresses.length==0){
            choice=new AlertDialog.Builder(this).setTitle(R.string.tile_title)
                .setMessage(R.string.native_control_pair_first)
                .setPositiveButton(R.string.tile_open_app,(d,w)->{
                    startActivity(new Intent(this,ConnectActivity.class));finish();
                }).setNegativeButton(android.R.string.cancel,null).create();
        }else{
            choice=new AlertDialog.Builder(this).setTitle(R.string.tile_choose).setItems(new NativeTvProfiles(this).labels(addresses),(d,w)->{
                if(!unlocked())return;
                RemoteTileStore store=new RemoteTileStore(this);
                if(!store.select(addresses[w])){status.setText(R.string.widget_setup_required);return;}
                TileService.requestListeningState(this,new ComponentName(this,RemoteTileService.class));
                RemoteWidgetTarget target=store.selected();
                if(configuration){finish();return;}
                if(target!=null)open(target);else status.setText(R.string.widget_setup_required);
            }).setNegativeButton(android.R.string.cancel,null).create();
        }
        AlertDialog current=choice;
        current.setOnDismissListener(d->{if(choice==current)choice=null;});
        current.show();
    }
    private void open(RemoteWidgetTarget target){
        if(!unlocked()||isFinishing())return;
        RemoteWidgetTarget verified=new RemoteTileStore(this).selected();
        if(verified==null||!verified.nonce.equals(target.nonce)){status.setText(R.string.widget_setup_required);return;}
        if(remote!=null)remote.close();
        status.setText(getString(R.string.tile_selected,new NativeTvProfiles(this).label(verified.address,verified.pin)));
        remote=NativeRemoteDialog.show(this,verified.address);
    }
    @Override protected void onPause(){
        if(choice!=null){choice.dismiss();choice=null;}
        if(remote!=null){remote.close();remote=null;}
        super.onPause();
        if(!isFinishing())finish();
    }
}
