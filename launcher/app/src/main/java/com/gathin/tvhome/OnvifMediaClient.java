package com.gathin.tvhome;

import android.content.Context;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.*;

/** Three bounded read-only requests on the selected direct LAN, without HTTP redirects/proxy. */
final class OnvifMediaClient implements AutoCloseable {
    private final Context context;private final String host,device,user,password;
    private final Network network;
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private Socket socket;
    String media;
    OnvifMediaClient(Context context,OnvifDiscovery.Result selected,String user,String password)throws Exception{
        this.context=context.getApplicationContext();host=selected.host;device=selected.deviceService;this.user=user;this.password=password;
        if(!OnvifMediaCodec.credential(user)||!OnvifMediaCodec.credential(password)||(user.isEmpty()&&!password.isEmpty())
            ||OnvifDiscoveryCodec.endpoint(device,InetAddress.getByName(host))==null)throw new IOException("Invalid camera");
        network=currentNetwork();if(network==null)throw new IOException("No LAN");
    }
    private Network currentNetwork(){
        CameraProfile placeholder=CameraProfile.of("00000000-0000-0000-0000-000000000000","Camera","rtsp://"+host+"/","","");
        return CameraReachability.network(context,placeholder);
    }
    private synchronized void own(Socket next)throws IOException{
        if(closed){next.close();throw new IOException("Closed");}socket=next;
    }
    private synchronized void discard(Socket old){
        try{old.close();}catch(IOException ignored){}
        if(socket==old)socket=null;
    }
    List<OnvifMediaCodec.Profile> profiles()throws Exception{
        media=OnvifMediaCodec.mediaEndpoint(call(device,OnvifMediaCodec.Operation.CAPABILITIES,null),host);
        if("https".equals(URI.create(device).getScheme())&&!"https".equals(URI.create(media).getScheme()))throw new IOException("TLS downgrade denied");
        return OnvifMediaCodec.profiles(call(media,OnvifMediaCodec.Operation.PROFILES,null));
    }
    String stream(OnvifMediaCodec.Profile profile)throws Exception{
        if(media==null||profile==null)throw new IOException("No profile");
        return OnvifMediaCodec.stream(call(media,OnvifMediaCodec.Operation.STREAM,profile.token),host);
    }
    private byte[] call(String endpoint,OnvifMediaCodec.Operation op,String token)throws Exception{
        if(closed||!network.equals(currentNetwork())||OnvifDiscoveryCodec.endpoint(endpoint,InetAddress.getByName(host))==null)
            throw new IOException("Network or endpoint denied");
        URI uri=URI.create(endpoint);boolean tls="https".equals(uri.getScheme());int port=uri.getPort()==-1?(tls?443:80):uri.getPort();
        byte[] body=OnvifMediaCodec.request(op,token,user,password);
        Socket raw=network.getSocketFactory().createSocket();own(raw);
        Runnable timeout=()->discard(raw);main.postDelayed(timeout,7000);
        try{
            raw.connect(new InetSocketAddress(InetAddress.getByName(host),port),2500);raw.setSoTimeout(2500);
            Socket connection=raw;
            if(tls){
                SSLSocketFactory factory=(SSLSocketFactory)SSLSocketFactory.getDefault();
                SSLSocket secure=(SSLSocket)factory.createSocket(raw,host,port,true);
                SSLParameters params=secure.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");secure.setSSLParameters(params);
                secure.startHandshake();connection=secure;
            }
            if(closed||!network.equals(currentNetwork()))throw new IOException("Network changed");
            OutputStream out=connection.getOutputStream();
            String header="POST "+uri.getRawPath()+" HTTP/1.1\r\nHost: "+host+":"+port+
                "\r\nContent-Type: application/soap+xml; charset=utf-8; action=\""+OnvifMediaCodec.action(op)+
                "\"\r\nContent-Length: "+body.length+"\r\nConnection: close\r\nAccept-Encoding: identity\r\n\r\n";
            out.write(header.getBytes(StandardCharsets.US_ASCII));out.write(body);out.flush();
            byte[] response=OnvifHttpResponse.read(connection.getInputStream());
            if(closed||!network.equals(currentNetwork()))throw new IOException("Network changed");
            return response;
        }finally{main.removeCallbacks(timeout);discard(raw);}
    }
    @Override public synchronized void close(){closed=true;if(socket!=null)discard(socket);}
}
