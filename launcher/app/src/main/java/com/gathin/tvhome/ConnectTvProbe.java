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
import io.github.avers2604.mytv.protocol.ConnectWire;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.UUID;
import java.security.SecureRandom;

/** Explicit foreground-only, two-minute pairing and volume trial. */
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
    private boolean pairedScreen;
    private final ConnectSessions sessions = new ConnectSessions(SystemClock::elapsedRealtime, new SecureRandom());
    private String code;
    private AlertDialog approval;
    private CompletableFuture<String> pendingApproval;
    private final ConnectTrustedPhones trusted;
    private final Runnable timeout=this::close;
    private ConnectTvProbe(Activity a){activity=a;cm=a.getSystemService(ConnectivityManager.class);trusted=new ConnectTrustedPhones(a);}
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
                code = sessions.beginPairing();
                android.graphics.Bitmap qr = null;
                try { qr = ConnectQrBitmap.create(io.github.avers2604.mytv.protocol.ConnectQr.encode(local.getHostAddress(), port, id.fingerprint)); }
                catch (Exception ignored) { /* manual mode stays available */ }
                final android.graphics.Bitmap qrBitmap = qr;
                main.post(() -> {
                    if (closed || !dialog.isShowing()) return;
                    String details = activity.getString(R.string.connect_probe_details,
                            local.getHostAddress(), port, id.fingerprint) + "\n\n" + activity.getString(R.string.connect_pair_code, code);
                    manualDetails = details;
                    if (qrBitmap != null) {
                        qrView.setImageBitmap(qrBitmap);
                        showQr = true;
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                    }
                    renderQr();
                    advertisement = new ConnectAdvertisement(activity);
                    advertisement.start(port, id.fingerprint, name -> {
                        if (!closed && !pairedScreen && dialog.isShowing()) {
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
                            serve(socket, network, local, prefix);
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
    private void serve(SSLSocket socket, Network network, InetAddress local, int prefix) throws IOException {
        String peer = UUID.randomUUID().toString(); // connection-local identity; never a client-provided ID
        try {
            ConnectWire.write(socket.getOutputStream(), ConnectWire.GREETING);
            String frame = ConnectWire.read(socket.getInputStream());
            if (frame == null) return; // old identity-only probe
            boolean resume = frame.startsWith("RESUME ");
            String resumeSecret = resume ? frame.substring(7) : null;
            String token;
            String persistent = null;
            if (resume) {
                token = trusted.allows(resumeSecret) ? sessions.resumeVerified(peer) : null;
            } else {
            boolean remember = frame.matches("REMEMBER [0-9]{6}");
            String pin = remember ? frame.substring(9) : ConnectWire.pairingCode(frame);
            if (pin == null || !sessions.requestPairing(peer, pin)) {
                ConnectWire.write(socket.getOutputStream(), "DENIED"); return;
            }
            CompletableFuture<String> grant = new CompletableFuture<>();
            java.util.concurrent.atomic.AtomicReference<String> remembered = new java.util.concurrent.atomic.AtomicReference<>();
            main.post(() -> {
                if (grant.isDone() || closed || !dialog.isShowing() || !valid(network, local, prefix)) {
                    sessions.denyPairing(); grant.complete(null); return;
                }
                pendingApproval = grant;
                AlertDialog.Builder prompt = new AlertDialog.Builder(activity)
                        .setTitle(R.string.connect_pair_approval)
                        .setMessage(activity.getString(remember ? R.string.connect_trust_peer : R.string.connect_pair_peer, socket.getInetAddress().getHostAddress()))
                        .setPositiveButton(R.string.connect_pair_allow, (d,w) ->
                                grant.complete(!closed && valid(network, local, prefix) ? sessions.approve(peer) : null))
                        .setNegativeButton(android.R.string.cancel, (d,w) -> { sessions.denyPairing(); grant.complete(null); });
                if (remember) prompt.setNeutralButton(R.string.connect_trust_allow, (d,w) -> {
                    String session = !closed && valid(network, local, prefix) ? sessions.approve(peer) : null;
                    if (session != null) remembered.set(trusted.issue());
                    grant.complete(session);
                });
                approval = prompt.create();
                approval.setOnDismissListener(d -> {
                    if (!grant.isDone()) { sessions.denyPairing(); grant.complete(null); }
                    if (pendingApproval == grant) { pendingApproval = null; approval = null; }
                });
                approval.show();
            });
            try { token = grant.get(60, TimeUnit.SECONDS); persistent = remembered.get(); }
            catch (Exception expired) {
                sessions.denyPairing(); grant.complete(null);
                main.post(() -> { if (pendingApproval == grant && approval != null) approval.dismiss(); });
                return;
            }
            }
            if (token == null || closed || !valid(network, local, prefix)) {
                ConnectWire.write(socket.getOutputStream(), "DENIED"); return;
            }
            ConnectWire.write(socket.getOutputStream(), "GRANTED " + token + (persistent == null ? "" : " " + persistent));
            socket.setSoTimeout(15000);
            main.post(() -> {
                if (!closed && dialog.isShowing()) {
                    pairedScreen = true;
                    qrView.setVisibility(android.view.View.GONE);
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
                    dialog.setMessage(activity.getString(R.string.connect_pair_active));
                }
            });
            while (!closed && valid(network, local, prefix)) {
                ConnectWire.Command command = ConnectWire.command(ConnectWire.read(socket.getInputStream()));
                if (command == null) break;
                FutureTask<String> job = new FutureTask<>(() -> {
                    if (closed || socket.isClosed() || !dialog.isShowing() || !valid(network, local, prefix)) return "DENIED";
                    if (resume && !trusted.allows(resumeSecret)) return "DENIED";
                    TvAction action = sessions.authorize(peer, command.token, command.sequence, command.action);
                    if (action == null || !ConnectWire.volume(action.id)) return "DENIED";
                    return TvActionDispatcher.execute(activity, action).name();
                });
                main.post(job);
                String result;
                try { result = job.get(2, TimeUnit.SECONDS); }
                catch (Exception timeout) { job.cancel(false); break; }
                ConnectWire.write(socket.getOutputStream(), result);
                if ("DENIED".equals(result)) break;
            }
        } finally {
            sessions.revoke(peer);
            // Once a valid code has been consumed, the owner must reopen the screen for another pair.
        }
    }

    private void renderQr() {
        if (closed || pairedScreen || manualDetails == null) return;
        qrView.setVisibility(showQr ? android.view.View.VISIBLE : android.view.View.GONE);
        dialog.setMessage(showQr ? activity.getString(R.string.connect_qr_instruction)
                + "\n" + activity.getString(R.string.connect_pair_code, code) : manualDetails);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(showQr ? R.string.connect_qr_manual : R.string.connect_qr_title);
    }

    @Override public void close(){
        synchronized(this){
            if(closed)return;closed=true;
            sessions.stop();
            try{if(client!=null)client.close();}catch(IOException ignored){}
            try{if(listener!=null)listener.close();}catch(IOException ignored){}
        }
        main.removeCallbacks(timeout);
        if (pendingApproval != null) pendingApproval.complete(null);
        if (approval != null) approval.dismiss();
        if (advertisement != null) { advertisement.close(); advertisement = null; }
        if(qrView!=null)qrView.setImageDrawable(null);
        if(dialog!=null&&dialog.isShowing())dialog.dismiss();
    }
}
