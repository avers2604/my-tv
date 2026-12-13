package io.github.avers2604.mytv.connect;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Explicit native Remote v2 discovery and user-selected resolution. No trusted data from DNS-SD. */
final class NativeRemoteDiscovery implements AutoCloseable {
    private final Activity activity;
    private final NsdManager nsd;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Map<String,NsdServiceInfo> candidates=new LinkedHashMap<>();
    private final Consumer<String> selected;
    private AlertDialog dialog;
    private TextView status;
    private LinearLayout rows;
    private NsdManager.DiscoveryListener listener;
    private NsdManager.ResolveListener resolving;
    private boolean closed;
    private final Runnable timeout=()->finish(R.string.native_finished);
    private final Runnable resolveTimeout=()->resolveFailed();

    private NativeRemoteDiscovery(Activity activity,Consumer<String> selected){
        this.activity=activity;this.selected=selected;
        nsd=(NsdManager)activity.getSystemService(Context.NSD_SERVICE);
    }
    static NativeRemoteDiscovery show(Activity activity,Consumer<String> selected){
        NativeRemoteDiscovery d=new NativeRemoteDiscovery(activity,selected);
        ScrollView scroll=new ScrollView(activity);
        LinearLayout layout=new LinearLayout(activity);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24,12,24,12);scroll.addView(layout);
        d.status=new TextView(activity);layout.addView(d.status);
        d.rows=new LinearLayout(activity);d.rows.setOrientation(LinearLayout.VERTICAL);layout.addView(d.rows);
        d.dialog=new AlertDialog.Builder(activity).setTitle(R.string.native_title)
            .setView(scroll).setNegativeButton(android.R.string.cancel,null).create();
        d.dialog.setOnDismissListener(x->d.close());d.dialog.show();
        d.render(R.string.native_searching);d.start();return d;
    }
    private void start(){
        if(nsd==null){finish(R.string.native_error);return;}
        listener=new NsdManager.DiscoveryListener(){
            @Override public void onDiscoveryStarted(String type){}
            @Override public void onDiscoveryStopped(String type){main.post(()->{if(listener==this)finish(R.string.native_finished);});}
            @Override public void onStartDiscoveryFailed(String type,int error){main.post(()->{if(listener==this)finish(R.string.native_error);});}
            @Override public void onStopDiscoveryFailed(String type,int error){main.post(()->{if(listener==this)finish(R.string.native_error);});}
            @Override public void onServiceFound(NsdServiceInfo service){
                String type=service.getServiceType(),name=service.getServiceName();
                main.post(()->{
                    if(closed||listener!=this||!NativeRemoteHint.accepts(type,name))return;
                    if(candidates.size()<32||candidates.containsKey(name)){
                        candidates.put(name,service);render(R.string.native_searching);
                    }
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service){
                String name=service.getServiceName();
                main.post(()->{if(!closed&&listener==this&&candidates.remove(name)!=null)render(R.string.native_searching);});
            }
        };
        try{nsd.discoverServices(NativeRemoteHint.TYPE,NsdManager.PROTOCOL_DNS_SD,listener);main.postDelayed(timeout,15000);}
        catch(RuntimeException unavailable){finish(R.string.native_error);}
    }
    private void render(int message){
        if(closed||!dialog.isShowing())return;
        status.setText(message);rows.removeAllViews();
        for(Map.Entry<String,NsdServiceInfo> e:candidates.entrySet()){
            Button button=new Button(activity);button.setAllCaps(false);
            button.setText(activity.getString(R.string.unverified_device,NativeRemoteHint.label(e.getKey())));
            NsdServiceInfo candidate=e.getValue();
            button.setEnabled(resolving==null);
            button.setOnClickListener(v->resolve(candidate));rows.addView(button);
        }
    }
    @SuppressWarnings("deprecation")
    private void resolve(NsdServiceInfo candidate){
        if(closed||resolving!=null||nsd==null)return;
        stop();
        resolving=new NsdManager.ResolveListener(){
            @Override public void onResolveFailed(NsdServiceInfo service,int error){
                main.post(()->{if(resolving==this)resolveFailed();});
            }
            @Override public void onServiceResolved(NsdServiceInfo service){
                main.post(()->{
                    if(closed||resolving!=this)return;
                    String address=NativeRemoteEndpoint.address(service.getServiceType(),service.getServiceName(),service.getHost(),service.getPort());
                    if(address==null){resolveFailed();return;}
                    close();selected.accept(address);
                });
            }
        };
        render(R.string.resolving);
        main.postDelayed(resolveTimeout,10000);
        try{nsd.resolveService(candidate,resolving);}
        catch(RuntimeException unavailable){resolveFailed();}
    }
    private void resolveFailed(){
        resolving=null;main.removeCallbacks(resolveTimeout);render(R.string.resolve_error);
    }
    private void stop(){
        main.removeCallbacks(timeout);
        NsdManager.DiscoveryListener old=listener;listener=null;
        if(old!=null&&nsd!=null)try{nsd.stopServiceDiscovery(old);}catch(RuntimeException ignored){}
    }
    private void finish(int message){stop();render(message);}
    @Override public void close(){
        if(closed)return;closed=true;stop();resolving=null;main.removeCallbacks(resolveTimeout);
        if(dialog!=null&&dialog.isShowing()){dialog.setOnDismissListener(null);dialog.dismiss();}
    }
}
