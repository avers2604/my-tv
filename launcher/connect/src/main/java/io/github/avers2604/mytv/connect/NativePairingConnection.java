package io.github.avers2604.mytv.connect;

import java.io.IOException;
import java.net.*;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.util.*;
import javax.net.ssl.*;

/** One explicit pairing attempt, bounded by the owning dialog's absolute deadlines. */
final class NativePairingConnection implements AutoCloseable {
    private Socket active;
    private boolean closed;
    private NativePairingExchange exchange;
    private X509Certificate client,server;
    void begin(String address,String expectedPin)throws Exception{
        boolean success=false;
        try{
            InetAddress ip=ConnectProbe.privateAddress(address);
            NativeClientIdentity identity=NativeClientIdentity.load();
            NativePairingTrust trust=new NativePairingTrust(expectedPin);
            SSLContext tls=SSLContext.getInstance("TLS");
            tls.init(new KeyManager[]{identity.manager},new TrustManager[]{trust},null);
            Socket tcp=new Socket();
            synchronized(this){if(closed){tcp.close();throw new IOException("Closed");}active=tcp;}
            tcp.connect(new InetSocketAddress(ip,6467),3000);
            SSLSocket socket=(SSLSocket)tls.getSocketFactory().createSocket(tcp,address,6467,true);
            synchronized(this){if(closed){socket.close();throw new IOException("Closed");}active=socket;}
            List<String> protocols=new ArrayList<>();
            for(String p:socket.getSupportedProtocols())if("TLSv1.2".equals(p)||"TLSv1.3".equals(p))protocols.add(p);
            if(protocols.isEmpty())throw new IOException("TLS unavailable");
            socket.setEnabledProtocols(protocols.toArray(new String[0]));
            socket.setSoTimeout(5000);socket.startHandshake();
            java.security.cert.Certificate[] local=socket.getSession().getLocalCertificates();
            if(local==null||local.length==0||!identity.certificate.equals(local[0]))throw new IOException("Client identity not negotiated");
            X509Certificate peer=trust.candidate();
            if(!peer.equals(socket.getSession().getPeerCertificates()[0]))throw new IOException("Peer mismatch");
            NativePairingExchange next=new NativePairingExchange(socket.getInputStream(),socket.getOutputStream());
            next.begin();
            synchronized(this){
                if(closed)throw new IOException("Closed");
                exchange=next;client=identity.certificate;server=peer;success=true;
            }
        }finally{if(!success)close();}
    }
    String finish(String code)throws Exception{
        NativePairingExchange next; X509Certificate a,b;
        synchronized(this){if(closed||exchange==null)throw new IOException("Not pairing");next=exchange;a=client;b=server;exchange=null;}
        try{
            next.finish((RSAPublicKey)a.getPublicKey(),(RSAPublicKey)b.getPublicKey(),code);
            if(!next.complete())throw new IOException("Incomplete pairing");
            synchronized(this){if(closed)throw new IOException("Closed");return NativePairingTrust.fingerprint(b);}
        }finally{close();}
    }
    @Override public synchronized void close(){
        closed=true;exchange=null;client=null;server=null;
        if(active!=null)try{active.close();}catch(IOException ignored){}
        active=null;
    }
}
