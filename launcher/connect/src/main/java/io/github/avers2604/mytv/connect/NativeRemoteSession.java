package io.github.avers2604.mytv.connect;

import android.os.Handler;
import com.google.protobuf.CodedInputStream;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.*;
import remote.Remotemessage.*;

/** One foreground native connection, with exact saved leaf pin and no automatic command replay. */
final class NativeRemoteSession implements AutoCloseable {
    interface Listener {
        void state(boolean ready);
        void ended();
    }
    private final Handler main;
    private final Listener listener;
    private final NativeRemoteProtocol protocol=new NativeRemoteProtocol();
    private final Object writeLock=new Object();
    private volatile boolean closed;
    private Socket active;
    private volatile SSLSocket channel;
    NativeRemoteSession(Handler main,Listener listener){this.main=main;this.listener=listener;}
    void start(String address,String pin){
        new Thread(()->run(address,pin),"MyTV-native-remote").start();
    }
    private void run(String address,String pin){
        try{
            if(ConnectIdentity.parse(pin)==null)throw new IOException("Saved pin required");
            InetAddress ip=ConnectProbe.privateAddress(address);
            NativeClientIdentity identity=NativeClientIdentity.load();
            NativePairingTrust trust=new NativePairingTrust(pin);
            SSLContext tls=SSLContext.getInstance("TLS");
            tls.init(new KeyManager[]{identity.manager},new TrustManager[]{trust},null);
            Socket tcp=new Socket();
            synchronized(this){if(closed){tcp.close();return;}active=tcp;}
            tcp.connect(new InetSocketAddress(ip,6466),3000);
            SSLSocket socket=(SSLSocket)tls.getSocketFactory().createSocket(tcp,address,6466,true);
            synchronized(this){if(closed){socket.close();return;}active=socket;channel=socket;}
            List<String> protocols=new ArrayList<>();
            for(String p:socket.getSupportedProtocols())if("TLSv1.2".equals(p)||"TLSv1.3".equals(p))protocols.add(p);
            if(protocols.isEmpty())throw new IOException("TLS unavailable");
            socket.setEnabledProtocols(protocols.toArray(new String[0]));
            socket.setSoTimeout(5000);socket.startHandshake();
            java.security.cert.Certificate[] local=socket.getSession().getLocalCertificates();
            if(local==null||local.length==0||!identity.certificate.equals(local[0]))throw new IOException("Client identity not negotiated");
            if(!trust.candidate().equals(socket.getSession().getPeerCertificates()[0]))throw new IOException("Peer mismatch");
            socket.setSoTimeout(45000);
            while(!closed){
                Runnable deadline=this::close;
                main.postDelayed(deadline,50000);
                try{
                    byte[] raw=NativeRemoteFrame.read(socket.getInputStream());
                    if(raw==null)break;
                    CodedInputStream coded=CodedInputStream.newInstance(raw);
                    coded.setRecursionLimit(16);
                    RemoteMessage incoming=RemoteMessage.parseFrom(coded);
                    RemoteMessage response=protocol.handle(incoming);
                    if(response!=null)write(response);
                    if(incoming.hasRemoteStart()||incoming.hasRemoteConfigure()||
                        incoming.hasRemoteImeKeyInject()||incoming.hasRemoteImeShowRequest()||incoming.hasRemoteImeBatchEdit()){
                        boolean ready=protocol.ready();
                        main.post(()->{if(!closed)listener.state(ready);});
                    }
                }finally{main.removeCallbacks(deadline);}
            }
        }catch(Exception unavailable){
            // No certificate, message or user data logged.
        }finally{close();main.post(listener::ended);}
    }
    boolean supports(RemoteKeyCode key){return !closed&&protocol.supports(key);}
    void send(RemoteKeyCode key)throws IOException{
        write(protocol.key(key));
    }
    boolean supportsHold(RemoteKeyCode key){return !closed&&protocol.supportsHold(key);}
    boolean supportsApps(){return !closed&&protocol.supportsApps();}
    boolean supportsIme(){return !closed&&protocol.supportsIme();}
    long imeSnapshot(){return closed?-1:protocol.imeSnapshot();}
    boolean sendText(long ticket,String text)throws IOException{
        synchronized(protocol){
            if(closed||ticket<0||ticket!=protocol.imeSnapshot())return false;
            write(protocol.text(ticket,text));return true;
        }
    }
    void launch(String pkg)throws IOException{write(protocol.app(pkg));}
    void hold(RemoteKeyCode key)throws IOException{
        // Fixed pulse, not an unbounded repeating job; attempt release even on interruption.
        write(protocol.key(key,RemoteDirection.START_LONG));
        try{
            Thread.sleep(600);
        }catch(InterruptedException interrupted){
            Thread.currentThread().interrupt();
        }finally{
            if(!closed)write(protocol.key(key,RemoteDirection.END_LONG));
        }
    }
    private void write(RemoteMessage message)throws IOException{
        synchronized(writeLock){
            SSLSocket socket=channel;
            if(closed||socket==null)throw new IOException("Disconnected");
            NativeRemoteFrame.write(socket.getOutputStream(),message.toByteArray());
        }
    }
    @Override public synchronized void close(){
        closed=true;channel=null;
        if(active!=null)try{active.close();}catch(IOException ignored){}
        active=null;
    }
}
