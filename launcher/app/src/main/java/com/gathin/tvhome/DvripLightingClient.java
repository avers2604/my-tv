package com.gathin.tvhome;

import android.content.Context;
import android.net.Network;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.Locale;

/** Explicit authenticated read-only diagnostic, fixed DVRIP port and two allowlisted sections. */
final class DvripLightingClient implements AutoCloseable {
    private final Context context;private final CameraProfile camera;
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean closed;private Socket socket;
    DvripLightingClient(Context context,CameraProfile camera){this.context=context.getApplicationContext();this.camera=camera;}
    private synchronized void own(Socket next)throws IOException{
        if(closed){next.close();throw new IOException("Closed");}socket=next;
    }
    private void check(Network network)throws IOException{
        if(closed||!network.equals(CameraReachability.network(context,camera)))throw new IOException("LAN unavailable");
    }
    private static JSONObject object(DvripLightingWire.Frame frame)throws Exception{
        JSONTokener tokener=new JSONTokener(frame.json);
        Object value=tokener.nextValue();
        if(!(value instanceof JSONObject)||tokener.nextClean()!=0)throw new IOException("JSON response");
        return (JSONObject)value;
    }
    private static DvripLightingWire.Frame exchange(Socket s,int session,int seq,int command,int reply,JSONObject payload)throws Exception{
        s.getOutputStream().write(DvripLightingWire.encode(session,seq,command,payload.toString()));
        s.getOutputStream().flush();return DvripLightingWire.read(s.getInputStream(),reply,seq);
    }
    DvripLightingStatus inspect(String username,String password)throws Exception{
        if(!OnvifMediaCodec.credential(username)||username.isEmpty()||!OnvifMediaCodec.credential(password))
            throw new IOException("Invalid credentials");
        Network network=CameraReachability.network(context,camera);if(network==null)throw new IOException("No LAN");
        Socket s=network.getSocketFactory().createSocket();own(s);
        Runnable deadline=this::close;main.postDelayed(deadline,12000);
        try{
            check(network);s.connect(new InetSocketAddress(InetAddress.getByName(camera.host()),34567),2500);
            s.setSoTimeout(2500);check(network);
            JSONObject login=new JSONObject().put("EncryptType","MD5").put("LoginType","DVRIP-Web")
                .put("UserName",username).put("PassWord",DvripLightingWire.sofia(password));
            DvripLightingWire.Frame first=exchange(s,0,0,DvripLightingWire.LOGIN,DvripLightingWire.LOGIN_REPLY,login);
            JSONObject response=object(first);
            if(response.optInt("Ret",-1)!=100)throw new IOException("Login denied");
            int sid=DvripLightingWire.session(response.optString("SessionID",""));
            if(first.session!=0&&first.session!=sid)throw new IOException("Session mismatch");
            String session=String.format(Locale.ROOT,"0x%08x",sid);
            JSONObject[] configs=new JSONObject[2];int index=0;
            for(DvripLightingWire.Section section:DvripLightingWire.Section.values()){
                check(network);
                JSONObject query=new JSONObject().put("Name",section.key).put(section.key,new JSONObject()).put("SessionID",session);
                DvripLightingWire.Frame frame=exchange(s,sid,index+1,DvripLightingWire.READ,DvripLightingWire.READ_REPLY,query);
                JSONObject reply=object(frame);
                if(frame.session!=sid||DvripLightingWire.session(reply.optString("SessionID",""))!=sid||!section.key.equals(reply.optString("Name","")))
                    throw new IOException("Response mismatch");
                if(reply.optInt("Ret",-1)==100)configs[index]=DvripLightingStatus.channel(reply.opt(section.key));
                index++;
            }
            check(network);return DvripLightingStatus.from(configs[0],configs[1]);
        }finally{main.removeCallbacks(deadline);close();}
    }
    @Override public synchronized void close(){
        closed=true;if(socket!=null){try{socket.close();}catch(IOException ignored){}socket=null;}
    }
}
