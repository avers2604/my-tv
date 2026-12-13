package io.github.avers2604.mytv.connect;
import java.net.*;
import java.io.IOException;
import java.security.cert.*;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.*;
import io.github.avers2604.mytv.protocol.ConnectWire;
import io.github.avers2604.mytv.protocol.ConnectCatalog;

/** Single connection, single in-flight operation; token never persisted. */
final class ConnectProbe implements AutoCloseable {
    private Socket active;
    private boolean closed;
    private SSLSocket channel;
    private String token;
    private long sequence;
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
    private SSLSocket open(String address,int port,String pin)throws Exception{
        InetAddress ip=privateAddress(address);
        if(port<1024||port>65535)throw new IllegalArgumentException("Invalid port");
        SSLContext tls=SSLContext.getInstance("TLS");tls.init(null,new TrustManager[]{trust(pin)},null);
        Socket tcp=new Socket();
        synchronized(this){if(closed){tcp.close();throw new IOException("Closed");}active=tcp;}
        tcp.connect(new InetSocketAddress(ip,port),3000);
        SSLSocket socket=(SSLSocket)tls.getSocketFactory().createSocket(tcp,address,port,true);
        synchronized(this){if(closed){socket.close();throw new IOException("Closed");}active=socket;}
        socket.setSoTimeout(3000);List<String> protocols=new ArrayList<>();
        for(String s:socket.getSupportedProtocols())if("TLSv1.2".equals(s)||"TLSv1.3".equals(s))protocols.add(s);
        if(protocols.isEmpty())throw new IOException("No TLS");
        socket.setEnabledProtocols(protocols.toArray(new String[0]));socket.startHandshake();
        if(!ConnectWire.GREETING.equals(ConnectWire.read(socket.getInputStream())))throw new IOException("Unexpected greeting");
        return socket;
    }
    boolean check(String address,int port,String pin)throws Exception{
        try { open(address,port,pin); return true; } finally { close(); }
    }
    private String newGrant;
    synchronized String takeGrant(){String value=newGrant;newGrant=null;return value;}
    boolean pair(String address,int port,String pin,String code)throws Exception{
        return authenticate(address,port,pin,"PAIR "+code);
    }
    boolean remember(String address,int port,String pin,String code)throws Exception{
        return authenticate(address,port,pin,"REMEMBER "+code);
    }
    boolean resume(String address,int port,String pin,String grant)throws Exception{
        return authenticate(address,port,pin,"RESUME "+grant);
    }
    private boolean authenticate(String address,int port,String pin,String request)throws Exception{
        boolean success=false;
        try {
            if(!(request.matches("(PAIR|REMEMBER) [0-9]{6}") || (request.startsWith("RESUME ") && ConnectWire.token(request.substring(7)))))return false;
            SSLSocket socket=open(address,port,pin);
            socket.setSoTimeout(65000);
            ConnectWire.write(socket.getOutputStream(),request);
            String reply=ConnectWire.read(socket.getInputStream());
            if(reply==null)return false;
            String[] fields=reply.split(" ",-1);
            if(fields.length<2||fields.length>3||!"GRANTED".equals(fields[0])||!ConnectWire.token(fields[1]))return false;
            if(fields.length==3&&(!request.startsWith("REMEMBER ")||!ConnectWire.token(fields[2])))return false;
            socket.setSoTimeout(3000);
            synchronized(this){
                if(closed)return false;
                channel=socket;token=fields[1];newGrant=fields.length==3?fields[2]:null;success=true;
            }
            return true;
        } finally { if(!success)close(); }
    }
    String command(String action)throws Exception{
        SSLSocket socket;String secret;long next;
        synchronized(this){
            if(closed||channel==null||token==null||!ConnectWire.volume(action))throw new IOException("Unavailable");
            socket=channel;secret=token;next=++sequence;
        }
        try {
            ConnectWire.write(socket.getOutputStream(),"CMD "+next+" "+secret+" "+action);
            String reply=ConnectWire.read(socket.getInputStream());
            if("SENT".equals(reply)||"FIXED_VOLUME".equals(reply)||"UNAVAILABLE".equals(reply))return reply;
            throw new IOException("Command denied or disconnected");
        } catch(Exception failure){close();throw failure;}
    }
    String tricolor()throws Exception{
        SSLSocket socket;String secret;long next;
        synchronized(this){
            if(closed||channel==null||token==null)throw new IOException("Unavailable");
            socket=channel;secret=token;next=++sequence;
        }
        try{
            ConnectWire.write(socket.getOutputStream(),"TRICOLOR "+next+" "+secret);
            String reply=ConnectWire.read(socket.getInputStream());
            if("SENT".equals(reply)||"HOME_REQUIRED".equals(reply)||"UNAVAILABLE".equals(reply))return reply;
            throw new IOException("Input request denied");
        }catch(Exception failure){close();throw failure;}
    }
    List<ConnectCatalog.Entry> catalog()throws Exception{
        SSLSocket socket;String secret;long next;
        synchronized(this){
            if(closed||channel==null||token==null)throw new IOException("Unavailable");
            socket=channel;secret=token;next=++sequence;
        }
        try{
            ConnectWire.write(socket.getOutputStream(),"CAT "+next+" "+secret);
            String reply=ConnectWire.read(socket.getInputStream());
            if("UNAVAILABLE".equals(reply))return null;
            if(!"CATALOG".equals(reply))throw new IOException("Catalog unavailable");
            return ConnectCatalog.read(socket.getInputStream());
        }catch(Exception failure){close();throw failure;}
    }
    String openApp(int index)throws Exception{
        SSLSocket socket;String secret;long next;
        synchronized(this){
            if(closed||channel==null||token==null||index<0||index>=ConnectCatalog.LIMIT)throw new IOException("Unavailable");
            socket=channel;secret=token;next=++sequence;
        }
        try{
            ConnectWire.write(socket.getOutputStream(),"OPEN "+next+" "+secret+" "+index);
            String reply=ConnectWire.read(socket.getInputStream());
            if("SENT".equals(reply)||"HOME_REQUIRED".equals(reply)||"UNAVAILABLE".equals(reply))return reply;
            throw new IOException("App request denied");
        }catch(Exception failure){close();throw failure;}
    }
    @Override public synchronized void close(){
        closed=true;token=null;channel=null;newGrant=null;
        try{if(active!=null)active.close();}catch(IOException ignored){}active=null;
    }
}
