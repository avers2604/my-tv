package com.gathin.tvhome;
import android.app.*;
import android.net.*;
import android.os.*;
import java.net.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.*;

/** Explicit foreground-only TLS diagnostic; no command or credential input. */
final class ConnectTvProbe implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ConnectivityManager cm;
    private volatile boolean closed;
    private SSLServerSocket listener;
    private SSLSocket client;
    private AlertDialog dialog;
    private ConnectAdvertisement advertisement;
    private final Runnable timeout=this::close;
    private ConnectTvProbe(Activity a){activity=a;cm=a.getSystemService(ConnectivityManager.class);}
    static ConnectTvProbe show(Activity a){
        ConnectTvProbe p=new ConnectTvProbe(a);
        p.dialog=new AlertDialog.Builder(a).setTitle(R.string.connect_probe_title)
            .setMessage(R.string.connect_probe_starting).setNegativeButton(android.R.string.cancel,null).create();
        p.dialog.setOnDismissListener(d->p.close());p.dialog.show();
        p.main.postDelayed(p.timeout,120000);
        new Thread(p::run,"MyTV-identity-probe").start();
        return p;
    }
    private boolean valid(Network n,InetAddress ip,int prefix){
        if(n==null||!n.equals(cm.getActiveNetwork()))return false;
        NetworkCapabilities caps=cm.getNetworkCapabilities(n);
        if(caps==null||caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            ||!(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))return false;
        LinkProperties lp=cm.getLinkProperties(n);
        if(lp==null)return false;
        for(LinkAddress link:lp.getLinkAddresses())if(ip.equals(link.getAddress())&&prefix==link.getPrefixLength())return true;
        return false;
    }
    private void run(){
        try{
            if(cm==null||closed)throw new IOException("No network");
            Network network=cm.getActiveNetwork();
            if(network==null)throw new IOException("No network");
            LinkProperties lp=cm.getLinkProperties(network);
            LinkAddress chosen=null;
            if(lp!=null)for(LinkAddress link:lp.getLinkAddresses()){
                if(ConnectLan.privateV4(link.getAddress())&&link.getPrefixLength()>=8&&link.getPrefixLength()<=30){chosen=link;break;}
            }
            if(chosen==null)throw new IOException("No LAN");
            InetAddress local=chosen.getAddress();int prefix=chosen.getPrefixLength();
            if(!valid(network,local,prefix))throw new IOException("No LAN");
            ConnectTvIdentity id=ConnectTvIdentity.load();
            try(SSLServerSocket server=(SSLServerSocket)id.tls.getServerSocketFactory().createServerSocket()){
                synchronized(this){if(closed)return;listener=server;}
                List<String> protocols=new ArrayList<>(),suites=new ArrayList<>();
                for(String s:server.getSupportedProtocols())if("TLSv1.2".equals(s)||"TLSv1.3".equals(s))protocols.add(s);
                for(String s:server.getSupportedCipherSuites())if(s.startsWith("TLS_AES_")||s.startsWith("TLS_CHACHA20_")
                    ||(s.startsWith("TLS_ECDHE_ECDSA_")&&(s.contains("_GCM_")||s.contains("CHACHA20"))))suites.add(s);
                if(protocols.isEmpty()||suites.isEmpty())throw new IOException("No TLS");
                server.setEnabledProtocols(protocols.toArray(new String[0]));server.setEnabledCipherSuites(suites.toArray(new String[0]));
                server.bind(new InetSocketAddress(local,0),2);server.setSoTimeout(750);
                int port=server.getLocalPort();
                main.post(() -> {
                    if (closed || !dialog.isShowing()) return;
                    String details = activity.getString(R.string.connect_probe_details,
                            local.getHostAddress(), port, id.fingerprint);
                    dialog.setMessage(details);
                    advertisement = new ConnectAdvertisement(activity);
                    advertisement.start(port, name -> {
                        if (!closed && dialog.isShowing())
                            dialog.setMessage(details + "\n\n" + (name == null
                                    ? activity.getString(R.string.connect_discovery_unavailable)
                                    : activity.getString(R.string.connect_discovery_name, name)));
                    });
                });
                long end=SystemClock.elapsedRealtime()+120000;int attempts=0;
                while(!closed&&attempts<8&&SystemClock.elapsedRealtime()<end&&valid(network,local,prefix)){
                    try(SSLSocket socket=(SSLSocket)server.accept()){
                        attempts++;
                        synchronized(this){if(closed)return;client=socket;}
                        if(!ConnectLan.sameSubnet(local,socket.getInetAddress(),prefix))continue;
                        socket.setSoTimeout(3000);socket.startHandshake();
                        if(!closed&&valid(network,local,prefix)){
                            socket.getOutputStream().write("MYTV-CONNECT-PROBE-1\n".getBytes(StandardCharsets.US_ASCII));
                            socket.getOutputStream().flush();
                        }
                    }catch(SocketTimeoutException ignored){}catch(IOException ignored){if(closed||server.isClosed())break;}
                    finally{synchronized(this){client=null;}}
                }
            }
        }catch(Exception e){
            main.post(()->{if(!closed&&dialog.isShowing())dialog.setMessage(activity.getString(R.string.connect_probe_error));});
            return;
        }
        main.post(this::close);
    }
    @Override public void close(){
        synchronized(this){
            if(closed)return;closed=true;
            try{if(client!=null)client.close();}catch(IOException ignored){}
            try{if(listener!=null)listener.close();}catch(IOException ignored){}
        }
        main.removeCallbacks(timeout);
        if (advertisement != null) { advertisement.close(); advertisement = null; }
        if(dialog!=null&&dialog.isShowing())dialog.dismiss();
    }
}
