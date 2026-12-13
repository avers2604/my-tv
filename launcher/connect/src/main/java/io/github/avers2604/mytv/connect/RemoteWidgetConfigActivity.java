package io.github.avers2604.mytv.connect;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;

/** Host-visible configuration only. No command execution from this exported activity. */
public final class RemoteWidgetConfigActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        setResult(RESULT_CANCELED);
        int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        if(!RemoteWidgetProvider.owns(this,id)){finish();return;}
        NativePairedTv store=new NativePairedTv(this);
        String[] addresses=store.addresses();
        if(addresses.length==0){
            new AlertDialog.Builder(this).setTitle(R.string.widget_title).setMessage(R.string.native_control_pair_first)
                .setPositiveButton(android.R.string.ok,(d,w)->finish()).setOnCancelListener(d->finish()).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle(R.string.widget_choose)
            .setItems(new NativeTvProfiles(this).labels(addresses),(d,w)->{
                String address=addresses[w];
                RemoteWidgetTarget target=RemoteWidgetTarget.of(address,store.pin(address));
                if(!RemoteWidgetProvider.bind(this,id,target)){finish();return;}
                RemoteWidgetProvider.update(this,id);
                setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish();
            }).setNegativeButton(android.R.string.cancel,(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
}
