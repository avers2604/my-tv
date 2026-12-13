package io.github.avers2604.mytv.connect;

import android.app.*;
import android.content.*;
import android.net.nsd.*;
import android.os.*;
import io.github.avers2604.mytv.protocol.ConnectCatalog;
import java.util.*;

/** Optional linked My TV catalog inside the native remote, no automatic fallback/replay. */
final class UnifiedCatalogDialog implements AutoCloseable {
    private final Activity activity;
    private final String nativePin;
    private final boolean tricolor;
    private int title(){return tricolor?R.string.unified_tricolor:R.string.unified_title;}
    private final SharedPreferences links;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final NsdManager nsd;
    private AlertDialog dialog;
    private NsdManager.DiscoveryListener discovery;
    private NsdManager.ResolveListener resolving;
    private ConnectProbe probe;
    private boolean closed;
    private final Runnable deadline=()->fail(R.string.unified_failed);

    private UnifiedCatalogDialog(Activity activity,String nativePin,boolean tricolor){
        this.activity=activity;this.nativePin=UnifiedTvLink.canonical(nativePin);this.tricolor=tricolor;
        links=activity.getSharedPreferences("native_custom_links_v1",Context.MODE_PRIVATE);
        nsd=(NsdManager)activity.getSystemService(Context.NSD_SERVICE);
    }
    static UnifiedCatalogDialog show(Activity activity,String nativePin){
        UnifiedCatalogDialog d=new UnifiedCatalogDialog(activity,nativePin,false);d.choose();return d;
    }
    static UnifiedCatalogDialog showTricolor(Activity activity,String nativePin){
        UnifiedCatalogDialog d=new UnifiedCatalogDialog(activity,nativePin,true);d.choose();return d;
    }
    private List<SavedTv> saved(){
        List<SavedTv> list=SavedTv.read(activity.getSharedPreferences("connect_identity_book",Context.MODE_PRIVATE)
            .getStringSet("identities",Collections.emptySet()));
        ConnectGrantVault vault=new ConnectGrantVault(activity);
        list.removeIf(tv->!vault.has(tv.pin));
        return list;
    }
    private void replace(AlertDialog next){
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();}
        dialog=next;next.setOnDismissListener(x->close());next.show();
    }
    private void message(int message){
        replace(new AlertDialog.Builder(activity).setTitle(title())
            .setMessage(message).setPositiveButton(android.R.string.ok,null).create());
    }
    private void choose(){
        if(nativePin==null){message(R.string.unified_failed);return;}
        List<SavedTv> options=saved();
        SavedTv linked=UnifiedTvLink.target(links.getString(nativePin,null),options);
        if(linked!=null){
            replace(new AlertDialog.Builder(activity).setTitle(title())
                .setMessage(activity.getString(R.string.unified_linked,linked.name))
                .setPositiveButton(tricolor?R.string.unified_tricolor:R.string.unified_open,null)
                .setNeutralButton(R.string.unified_change,null)
                .setNegativeButton(android.R.string.cancel,null).create());
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->discover(linked));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->pick(options));
        }else pick(options);
    }
    private void pick(List<SavedTv> options){
        if(options.isEmpty()){message(tricolor?R.string.unified_tricolor_pair:R.string.unified_pair_first);return;}
        String[] names=new String[options.size()];
        for(int i=0;i<names.length;i++)names[i]=options.get(i).name;
        replace(new AlertDialog.Builder(activity).setTitle(R.string.unified_choose)
            .setItems(names,null).setNegativeButton(android.R.string.cancel,null).create());
        dialog.getListView().setOnItemClickListener((parent,view,position,id)->confirm(options.get(position)));
    }
    private void confirm(SavedTv tv){
        replace(new AlertDialog.Builder(activity).setTitle(R.string.unified_choose)
            .setMessage(activity.getString(R.string.unified_confirm,tv.name))
            .setPositiveButton(android.R.string.ok,null).setNegativeButton(android.R.string.cancel,null).create());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(closed)return;
            links.edit().putString(nativePin,tv.pin).apply();discover(tv);
        });
    }
    private void progress(int message){
        replace(new AlertDialog.Builder(activity).setTitle(title())
            .setMessage(message).setNegativeButton(android.R.string.cancel,null).create());
    }
    private void discover(SavedTv tv){
        if(closed||nsd==null){fail(R.string.unified_failed);return;}
        progress(R.string.unified_search);
        discovery=new NsdManager.DiscoveryListener(){
            public void onDiscoveryStarted(String type){}
            public void onDiscoveryStopped(String type){}
            public void onStartDiscoveryFailed(String type,int error){main.post(()->{if(discovery==this)fail(R.string.unified_failed);});}
            public void onStopDiscoveryFailed(String type,int error){}
            public void onServiceLost(NsdServiceInfo info){}
            public void onServiceFound(NsdServiceInfo info){
                main.post(()->{
                    if(closed||discovery!=this||!tv.matches(info.getServiceName()))return;
                    stopDiscovery();resolve(tv,info);
                });
            }
        };
        main.postDelayed(deadline,15000);
        try{nsd.discoverServices("_mytvconnect._tcp.",NsdManager.PROTOCOL_DNS_SD,discovery);}
        catch(RuntimeException unavailable){fail(R.string.unified_failed);}
    }
    private void stopDiscovery(){
        NsdManager.DiscoveryListener old=discovery;discovery=null;
        if(old!=null)try{nsd.stopServiceDiscovery(old);}catch(RuntimeException ignored){}
    }
    @SuppressWarnings("deprecation")
    private void resolve(SavedTv tv,NsdServiceInfo candidate){
        main.removeCallbacks(deadline);
        resolving=new NsdManager.ResolveListener(){
            public void onResolveFailed(NsdServiceInfo info,int error){main.post(()->{if(resolving==this)fail(R.string.unified_failed);});}
            public void onServiceResolved(NsdServiceInfo info){
                main.post(()->{
                    if(closed||resolving!=this)return;
                    resolving=null;main.removeCallbacks(deadline);
                    String address=ConnectEndpoint.address(info.getHost(),info.getPort());
                    if(address==null||!tv.matches(info.getServiceName())){fail(R.string.unified_failed);return;}
                    load(tv,address,info.getPort());
                });
            }
        };
        main.postDelayed(deadline,10000);
        try{nsd.resolveService(candidate,resolving);}
        catch(RuntimeException unavailable){fail(R.string.unified_failed);}
    }
    private void load(SavedTv tv,String address,int port){
        if(closed||UnifiedTvLink.target(tv.pin,saved())==null){fail(R.string.unified_pair_first);return;}
        progress(tricolor?R.string.unified_tricolor_sending:R.string.tv_catalog_loading);
        ConnectProbe current=new ConnectProbe();probe=current;
        main.postDelayed(deadline,12000);
        new Thread(()->{
            List<ConnectCatalog.Entry> entries=null;boolean success=false;String inputResult=null;
            try{
                String secret=new ConnectGrantVault(activity).read(tv.pin);
                if(secret!=null&&current.resume(address,port,tv.pin,secret)){
                    if(tricolor)inputResult=current.tricolor();else entries=current.catalog();success=true;
                }
            }catch(Exception ignored){}
            final List<ConnectCatalog.Entry> result=entries;final boolean ok=success;final String switched=inputResult;
            main.post(()->{
                if(closed||probe!=current)return;
                main.removeCallbacks(deadline);
                if(tricolor){
                    current.close();probe=null;
                    message(!ok?R.string.unified_tricolor_uncertain:"SENT".equals(switched)?R.string.unified_tricolor_sent:
                        "HOME_REQUIRED".equals(switched)?R.string.unified_tricolor_home:R.string.unified_tricolor_unavailable);return;
                }
                if(!ok){fail(R.string.unified_failed);return;}
                if(result==null){fail(R.string.tv_catalog_unavailable);return;}
                if(result.isEmpty()){fail(R.string.tv_catalog_empty);return;}
                showCatalog(tv,current,result);
            });
        },"MyTV-unified-catalog").start();
    }
    private void showCatalog(SavedTv tv,ConnectProbe current,List<ConnectCatalog.Entry> entries){
        String[] rows=new String[entries.size()];
        for(int i=0;i<rows.length;i++)rows[i]=entries.get(i).label+"\n"+entries.get(i).pkg;
        replace(new AlertDialog.Builder(activity).setTitle(activity.getString(R.string.unified_catalog_for,tv.name))
            .setItems(rows,null).setNegativeButton(android.R.string.cancel,null).create());
        dialog.getListView().setOnItemClickListener((parent,view,position,id)->open(current,position));
    }
    private void open(ConnectProbe current,int index){
        if(closed||probe!=current)return;
        progress(R.string.unified_opening);main.postDelayed(deadline,5000);
        new Thread(()->{
            String response=null;
            try{response=current.openApp(index);}catch(Exception ignored){}
            final String result=response;
            main.post(()->{
                if(closed||probe!=current)return;
                main.removeCallbacks(deadline);current.close();probe=null;
                message("SENT".equals(result)?R.string.tv_catalog_sent:"HOME_REQUIRED".equals(result)?
                    R.string.tv_catalog_home:"UNAVAILABLE".equals(result)?R.string.tv_catalog_unavailable:R.string.native_control_uncertain);
            });
        },"MyTV-unified-open").start();
    }
    private void fail(int message){
        if(closed)return;
        main.removeCallbacks(deadline);stopDiscovery();resolving=null;
        if(probe!=null){probe.close();probe=null;}
        message(message);
    }
    @Override public void close(){
        if(closed)return;closed=true;main.removeCallbacks(deadline);stopDiscovery();resolving=null;
        if(probe!=null){probe.close();probe=null;}
        if(dialog!=null){dialog.setOnDismissListener(null);dialog.dismiss();dialog=null;}
    }
}
