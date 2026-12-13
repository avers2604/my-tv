package io.github.avers2604.mytv.connect;
import java.net.*;
import java.io.IOException;
import java.security.cert.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.*;

final class ConnectProbe implements AutoCloseable {
    private Socket active;
    private boolean closed;
    static X509TrustManager trust(String pin){
        if(ConnectIdentity.parse(pin)==null)throw new IllegalArgumentException("Invalid pin");
        return new X509TrustManager(){
            public void checkClientTrusted(X509Certificate[] c,String a)throws CertificateException{throw new CertificateException("Client not supported");}
            public void checkServerTrusted(X509Certificate[] c,String a)throws CertificateException{
                if(c==null||c.length!=1||c[0]==null)throw new CertificateException("Invalid chain");
                c[0].checkValidity();
                if(!ConnectIdentity.matches(pin,c[0].getEncoded()))throw new CertificateException("Pin mismatch");
            }
            public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
        };
    }
    static InetAddress privateAddress(String text)throws Exception{
        if(text==null||!text.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))throw new IllegalArgumentException("IPv4 required");
        String[] parts=text.split("\\.");byte[] b=new byte[4];
        for(int i=0;i<4;i++){int v=Integer.parseInt(parts[i]);if(v>255)throw new IllegalArgumentException("Invalid IP");b[i]=(byte)v;}
        int x=b[0]&255,y=b[1]&255;
        if(!(x==10||(x==172&&y>=16&&y<=31)||(x==192&&y==168)))throw new IllegalArgumentException("Private LAN required");
        return InetAddress.getByAddress(b);
    }
    boolean check(String address,int port,String pin)throws Exception{
        InetAddress ip=privateAddress(address);
        if(port<1024||port>65535)throw new IllegalArgumentException("Invalid port");
        SSLContext tls=SSLContext.getInstance("TLS");tls.init(null,new TrustManager[]{trust(pin)},null);
        try(Socket tcp=new Socket()){
            synchronized(this){if(closed)return false;active=tcp;}
            tcp.connect(new InetSocketAddress(ip,port),3000);
            try(SSLSocket socket=(SSLSocket)tls.getSocketFactory().createSocket(tcp,address,port,true)){
                synchronized(this){if(closed)return false;active=socket;}
                socket.setSoTimeout(3000);List<String> protocols=new ArrayList<>();
                for(String s:socket.getSupportedProtocols())if("TLSv1.2".equals(s)||"TLSv1.3".equals(s))protocols.add(s);
                if(protocols.isEmpty())return false;
                socket.setEnabledProtocols(protocols.toArray(new String[0]));socket.startHandshake();
                for(byte b:"MYTV-CONNECT-PROBE-1\n".getBytes(StandardCharsets.US_ASCII))
                    if(socket.getInputStream().read()!=(b&255))return false;
                return true;
            }
        }finally{close();}
    }
    @Override public synchronized void close(){
        closed=true;try{if(active!=null)active.close();}catch(IOException ignored){}active=null;
    }
}
