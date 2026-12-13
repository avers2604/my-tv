package com.gathin.tvhome;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.net.*;
import android.os.*;
import java.io.IOException;
import java.net.*;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.*;
import io.github.avers2604.mytv.protocol.ConnectWire;
import io.github.avers2604.mytv.protocol.ConnectCatalog;

/** Owner-started, trusted-phone-only listener. No UI launches, pairing, wake locks or boot start. */
public final class ConnectService extends Service {
    private static final String CHANNEL = "mytv_connect_active";
    static final String EXTRA_APPS = "connect_allow_apps";
    private boolean allowApps;
    static final String EXTRA_TRICOLOR="connect_allow_tricolor";
    private boolean allowTricolor;
    private static final String STOP = "com.gathin.tvhome.CONNECT_STOP";
    private static final int NOTIFICATION = 4601;
    private static ConnectService instance;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ConnectSessions sessions = new ConnectSessions(SystemClock::elapsedRealtime, new SecureRandom());
    private final ConnectAcceptBudget budget = new ConnectAcceptBudget();
    private volatile boolean closed;
    private volatile boolean listening;
    private ConnectivityManager cm;
    private Network network;
    private InetAddress local;
    private int prefix;
    private boolean registered;
    private ConnectAdvertisement advertisement;
    private SSLServerSocket server;
    private SSLSocket client;
    private Thread worker;
    private ConnectTrustedPhones trusted;
    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { checkNetwork(); }
        @Override public void onLost(Network n) { if (n.equals(network)) stopNow(); else checkNetwork(); }
        @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { checkNetwork(); }
        @Override public void onLinkPropertiesChanged(Network n, LinkProperties p) { checkNetwork(); }
    };

    static boolean active() { return instance != null && !instance.closed; }
    static boolean ready() { return active() && instance.listening; }
    static void stop(Context context) {
        if (instance != null) instance.stopNow();
        context.stopService(new Intent(context, ConnectService.class));
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) { stopNow(); return START_NOT_STICKY; }
        if (closed) { stopSelf(); return START_NOT_STICKY; }
        if (worker != null) return START_NOT_STICKY;
        instance = this;
        allowApps=intent!=null&&intent.getBooleanExtra(EXTRA_APPS,false);
        allowTricolor=intent!=null&&intent.getBooleanExtra(EXTRA_TRICOLOR,false);
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,getString(R.string.connect_service_title),NotificationManager.IMPORTANCE_LOW));
            PendingIntent end = PendingIntent.getService(this,0,new Intent(this,ConnectService.class).setAction(STOP),
                    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent settings = PendingIntent.getActivity(this,0,new Intent(this,LauncherSettingsActivity.class),
                    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification notification = new Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_share)
                .setContentTitle(getString(R.string.connect_service_title))
                .setContentText(getString(allowApps&&allowTricolor?R.string.connect_service_apps_tricolor_notice:
                    allowTricolor?R.string.connect_service_tricolor_notice:allowApps?R.string.connect_service_apps_notice:R.string.connect_service_notice))
                .setContentIntent(settings).setOngoing(true)
                .addAction(new Notification.Action.Builder(null,getString(R.string.connect_service_stop),end).build()).build();
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            else startForeground(NOTIFICATION,notification);
            trusted = new ConnectTrustedPhones(this);
            cm = getSystemService(ConnectivityManager.class);
            if (trusted.list().isEmpty() || cm == null) { stopNow(); return START_NOT_STICKY; }
            network = cm.getActiveNetwork();
            if (network == null) { stopNow(); return START_NOT_STICKY; }
            LinkProperties lp = cm.getLinkProperties(network);
            if (lp != null) for (LinkAddress link : lp.getLinkAddresses()) {
                if (ConnectLan.privateV4(link.getAddress()) && link.getPrefixLength() >= 8 && link.getPrefixLength() <= 30) {
                    local = link.getAddress(); prefix = link.getPrefixLength(); break;
                }
            }
            if (!validNetwork()) { stopNow(); return START_NOT_STICKY; }
            cm.registerDefaultNetworkCallback(callback,main);
            registered = true;
            worker = new Thread(this::run,"MyTV-connect-service"); worker.start();
        } catch (RuntimeException failure) { stopNow(); }
        return START_NOT_STICKY;
    }

    private boolean validNetwork() {
        if (closed || cm == null || network == null || local == null || !network.equals(cm.getActiveNetwork())) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        if (caps == null || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                || !(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))) return false;
        LinkProperties lp = cm.getLinkProperties(network);
        if (lp != null) for (LinkAddress link:lp.getLinkAddresses())
            if (local.equals(link.getAddress()) && prefix == link.getPrefixLength()) return true;
        return false;
    }
    private void checkNetwork() { if (!closed && !validNetwork()) stopNow(); }

    private void run() {
        try {
            ConnectTvIdentity identity = ConnectTvIdentity.load();
            try (SSLServerSocket listener=(SSLServerSocket)identity.tls.getServerSocketFactory().createServerSocket()) {
                synchronized (this) { if (closed) return; server=listener; }
                List<String> protocols=new ArrayList<>(), suites=new ArrayList<>();
                for(String s:listener.getSupportedProtocols())if("TLSv1.2".equals(s)||"TLSv1.3".equals(s))protocols.add(s);
                for(String s:listener.getSupportedCipherSuites())if(s.startsWith("TLS_AES_")||s.startsWith("TLS_CHACHA20_")
                    ||(s.startsWith("TLS_ECDHE_ECDSA_")&&(s.contains("_GCM_")||s.contains("CHACHA20"))))suites.add(s);
                if(protocols.isEmpty()||suites.isEmpty()||!validNetwork())throw new IOException("TLS/LAN unavailable");
                listener.setEnabledProtocols(protocols.toArray(new String[0]));
                listener.setEnabledCipherSuites(suites.toArray(new String[0]));
                listener.bind(new InetSocketAddress(local,0),2);
                int port=listener.getLocalPort();
                main.post(()->{
                    if(closed)return;
                    listening=true;
                    advertisement=new ConnectAdvertisement(this);
                    advertisement.start(port,identity.fingerprint,name->{if(!closed&&name==null)stopNow();});
                });
                while(!closed){
                    long delay=budget.delay(SystemClock.elapsedRealtime());
                    if(delay>0){Thread.sleep(delay);continue;}
                    try(SSLSocket socket=(SSLSocket)listener.accept()){
                        if(!budget.accept(SystemClock.elapsedRealtime()))continue;
                        synchronized(this){if(closed)return;client=socket;}
                        if(!validNetwork()||!ConnectLan.sameSubnet(local,socket.getInetAddress(),prefix))continue;
                        socket.setSoTimeout(3000);
                        Runnable deadline=()->closeSocket(socket);
                        main.postDelayed(deadline,10000);
                        try{socket.startHandshake();authenticate(socket,deadline);}
                        finally{main.removeCallbacks(deadline);}
                    }catch(IOException ignored){if(closed||listener.isClosed())break;}
                    finally{synchronized(this){client=null;}}
                }
            }
        }catch(Exception unavailable){
            // No retries or wakeups on an unavailable network/identity.
        }finally{main.post(this::stopNow);}
    }

    private void authenticate(SSLSocket socket,Runnable handshakeDeadline)throws IOException {
        String peer=UUID.randomUUID().toString();
        try {
            ConnectWire.write(socket.getOutputStream(),ConnectWire.GREETING);
            String frame=ConnectWire.read(socket.getInputStream());
            String secret=frame!=null&&frame.startsWith("RESUME ")?frame.substring(7):null;
            String token=validNetwork()&&ConnectWire.token(secret)&&trusted.allows(secret)?sessions.resumeVerified(peer):null;
            if(token==null){ConnectWire.write(socket.getOutputStream(),"DENIED");return;}
            ConnectWire.write(socket.getOutputStream(),"GRANTED "+token);
            main.removeCallbacks(handshakeDeadline);
            socket.setSoTimeout(60000);
            List<ConnectCatalog.Entry> snapshot=java.util.Collections.emptyList();
            // Bound total frame duration as well as individual socket reads.
            while(!closed&&validNetwork()){
                Runnable frameDeadline=()->closeSocket(socket);
                main.postDelayed(frameDeadline,65000);
                try {
                    String raw=ConnectWire.read(socket.getInputStream());
                    ConnectCatalog.Request apps=ConnectCatalog.request(raw);
                    if(apps!=null){
                        if(!validNetwork()||!trusted.allows(secret)
                            ||!sessions.authorizeCatalog(peer,apps.token,apps.sequence)){
                            ConnectWire.write(socket.getOutputStream(),"DENIED");return;
                        }
                        if(!allowApps){ConnectWire.write(socket.getOutputStream(),"UNAVAILABLE");continue;}
                        if(apps.index<0){
                            snapshot=ConnectTvCatalog.list(this);
                            if(!validNetwork()||!trusted.allows(secret))return;
                            ConnectCatalog.write(socket.getOutputStream(),snapshot);
                        }else{
                            if(apps.index>=snapshot.size()){ConnectWire.write(socket.getOutputStream(),"UNAVAILABLE");continue;}
                            ConnectCatalog.Entry selected=snapshot.get(apps.index);
                            FutureTask<String> launch=new FutureTask<>(()->{
                                if(closed||socket.isClosed()||!validNetwork()||!trusted.allows(secret)||!allowApps)return "DENIED";
                                return ConnectTvCatalog.open(this,selected);
                            });
                            main.post(launch);
                            String result;
                            try{result=launch.get(2,TimeUnit.SECONDS);}
                            catch(Exception expired){launch.cancel(false);return;}
                            ConnectWire.write(socket.getOutputStream(),result);
                            if("DENIED".equals(result))return;
                        }
                        continue;
                    }
                    ConnectWire.Command tricolor=ConnectWire.tricolorCommand(raw);
                    if(tricolor!=null){
                        FutureTask<String> switchInput=new FutureTask<>(()->{
                            if(closed||socket.isClosed()||!validNetwork()||!trusted.allows(secret))return "DENIED";
                            TvAction action=sessions.authorize(peer,tricolor.token,tricolor.sequence,tricolor.action);
                            if(action!=TvAction.TRICOLOR)return "DENIED";
                            if(!allowTricolor)return "UNAVAILABLE";
                            if(!MainActivity.remoteHomeFocused)return "HOME_REQUIRED";
                            return TvActionDispatcher.execute(this,action).name();
                        });
                        main.post(switchInput);
                        String result;
                        try{result=switchInput.get(2,TimeUnit.SECONDS);}
                        catch(Exception expired){switchInput.cancel(false);return;}
                        ConnectWire.write(socket.getOutputStream(),result);
                        if("DENIED".equals(result))return;
                        continue;
                    }
                    ConnectWire.Command command=ConnectWire.command(raw);
                    if(command==null)return;
                    FutureTask<String> job=new FutureTask<>(()->{
                        if(closed||socket.isClosed()||!validNetwork()||!trusted.allows(secret))return "DENIED";
                        TvAction action=sessions.authorize(peer,command.token,command.sequence,command.action);
                        if(action==null||!ConnectWire.volume(action.id))return "DENIED";
                        return TvActionDispatcher.execute(this,action).name();
                    });
                    main.post(job);
                    String result;
                    try{result=job.get(2,TimeUnit.SECONDS);}
                    catch(Exception expired){job.cancel(false);return;}
                    ConnectWire.write(socket.getOutputStream(),result);
                    if("DENIED".equals(result))return;
                }finally{main.removeCallbacks(frameDeadline);}
            }
        }finally{sessions.revoke(peer);}
    }

    private static void closeSocket(Socket socket){try{socket.close();}catch(IOException ignored){}}
    private void shutdown(){
        synchronized(this){
            if(closed)return;
            closed=true;listening=false;sessions.stop();
            if(client!=null)closeSocket(client);
            try{if(server!=null)server.close();}catch(IOException ignored){}
            if(worker!=null)worker.interrupt();
        }
        if(registered){try{cm.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}registered=false;}
        if(advertisement!=null){advertisement.close();advertisement=null;}
        if(instance==this)instance=null;
    }
    private void stopNow(){shutdown();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy(){shutdown();super.onDestroy();}
}
