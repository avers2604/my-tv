package com.gathin.tvhome;

import android.content.Context;
import android.net.*;
import java.net.*;

/** One TCP reachability test on the current directly attached local network, no RTSP auth or scan. */
final class CameraReachability {
    private CameraReachability(){}
    static boolean test(Context context,CameraProfile camera){
        try{
            ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);
            if(cm==null)return false;
            Network network=cm.getActiveNetwork();
            if(network==null)return false;
            NetworkCapabilities caps=cm.getNetworkCapabilities(network);
            LinkProperties props=cm.getLinkProperties(network);
            if(caps==null||props==null||caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                ||!(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))return false;
            InetAddress peer=InetAddress.getByName(camera.host()); // validated numeric IPv4, no DNS lookup
            boolean local=false;
            for(LinkAddress link:props.getLinkAddresses())
                if(ConnectLan.sameSubnet(link.getAddress(),peer,link.getPrefixLength()))local=true;
            if(!local)return false;
            try(Socket socket=network.getSocketFactory().createSocket()){
                socket.connect(new InetSocketAddress(peer,camera.port()),2000);
                return network.equals(cm.getActiveNetwork());
            }
        }catch(Exception unavailable){return false;}
    }
}
