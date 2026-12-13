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
    private android.widget.ImageView qrView;
    private String manualDetails;
    private boolean showQr;
    private final Runnable timeout=this::close;
    private ConnectTvProbe(Activity a){activity=a;cm=a.getSystemService(ConnectivityManager.class);}
    static ConnectTvProbe show(Activity a){
        ConnectTvProbe p=new ConnectTvProbe(a);
        p.qrView = new android.widget.ImageView(a);
        p.qrView.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        p.qrView.setAdjustViewBounds(true);
        p.qrView.setMaxHeight(Math.min(320, a.getResources().getDisplayMetrics().heightPixels / 3));
        p.qrView.setContentDescription(a.getString(R.string.connect_qr_title));
        p.qrView.setVisibility(android.view.View.GONE);
        p.dialog=new AlertDialog.Builder(a).setTitle(R.string.connect_probe_title)
            .setMessage(R.string.connect_probe_starting).setView(p.qrView)
            .setNeutralButton(R.string.connect_qr_manual,null)
            .setNegativeButton(android.R.string.cancel,null).create();
        p.dialog.setOnDismissListener(d->p.close());p.dialog.show();
        p.dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        p.dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            p.showQr = !p.showQr; p.renderQr();
        });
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
                android.graphics.Bitmap qr = null;
                try { qr = ConnectQrBitmap.create(io.github.avers2604.mytv.protocol.ConnectQr.encode(local.getHostAddress(), port, id.fingerprint)); }
                catch (Exception ignored) { /* manual mode stays available */ }
                final android.graphics.Bitmap qrBitmap = qr;
                main.post(() -> {
                    if (closed || !dialog.isShowing()) return;
                    String details = activity.getString(R.string.connect_probe_details,
                            local.getHostAddress(), port, id.fingerprint);
                    manualDetails = details;
                    if (qrBitmap != null) {
                        qrView.setImageBitmap(qrBitmap);
                        showQr = true;
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                    }
                    renderQr();
                    advertisement = new ConnectAdvertisement(activity);
                    advertisement.start(port, name -> {
                        if (!closed && dialog.isShowing()) {
                            manualDetails = details + "\n\n" + (name == null
                                    ? activity.getString(R.string.connect_discovery_unavailable)
                                    : activity.getString(R.string.connect_discovery_name, name));
                            renderQr();
                        }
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
    private void renderQr() {
        if (closed || manualDetails == null) return;
        qrView.setVisibility(showQr ? android.view.View.VISIBLE : android.view.View.GONE);
        dialog.setMessage(showQr ? activity.getString(R.string.connect_qr_instruction) : manualDetails);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(showQr ? R.string.connect_qr_manual : R.string.connect_qr_title);
    }

    @Override public void close(){
        synchronized(this){
            if(closed)return;closed=true;
            try{if(client!=null)client.close();}catch(IOException ignored){}
            try{if(listener!=null)listener.close();}catch(IOException ignored){}
        }
        main.removeCallbacks(timeout);
        if (advertisement != null) { advertisement.close(); advertisement = null; }
        if(qrView!=null)qrView.setImageDrawable(null);
        if(dialog!=null&&dialog.isShowing())dialog.dismiss();
    }
}
