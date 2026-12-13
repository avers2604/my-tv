package io.github.avers2604.mytv.connect;

import java.io.IOException;
import remote.Remotemessage.*;

/** Minimal native Remote v2 negotiation, only keys and supported power/volume features. */
final class NativeRemoteProtocol {
    static final int PING=1, KEY=2, POWER=32, VOLUME=64;
    static final int OFFERED=PING|KEY|POWER|VOLUME;
    private int features;
    private boolean configured, ready;

    synchronized RemoteMessage handle(RemoteMessage incoming)throws IOException{
        if(incoming.hasRemoteError())throw new IOException("TV reported a protocol error");
        if(incoming.hasRemoteConfigure()){
            features=incoming.getRemoteConfigure().getCode1()&OFFERED;
            if((features&KEY)==0)throw new IOException("TV key feature unavailable");
            configured=true;ready=false;
            return RemoteMessage.newBuilder().setRemoteConfigure(RemoteConfigure.newBuilder()
                .setCode1(features).setDeviceInfo(RemoteDeviceInfo.newBuilder()
                    .setUnknown1(1).setUnknown2("1").setPackageName("atvremote").setAppVersion("1.0.0"))).build();
        }
        if(incoming.hasRemoteSetActive()){
            if(!configured)throw new IOException("Configure first");
            return RemoteMessage.newBuilder().setRemoteSetActive(RemoteSetActive.newBuilder().setActive(features)).build();
        }
        if(incoming.hasRemotePingRequest()){
            return RemoteMessage.newBuilder().setRemotePingResponse(RemotePingResponse.newBuilder()
                .setVal1(incoming.getRemotePingRequest().getVal1())).build();
        }
        if(incoming.hasRemoteStart()){
            if(!configured)throw new IOException("Configure first");
            ready=true;
        }
        return null;
    }
    synchronized boolean ready(){return ready;}
    synchronized boolean supports(RemoteKeyCode key){
        if(!ready||key==null)return false;
        switch(key){
            case KEYCODE_POWER:return (features&POWER)!=0;
            case KEYCODE_VOLUME_UP:case KEYCODE_VOLUME_DOWN:case KEYCODE_VOLUME_MUTE:return (features&VOLUME)!=0;
            case KEYCODE_DPAD_UP:case KEYCODE_DPAD_DOWN:case KEYCODE_DPAD_LEFT:case KEYCODE_DPAD_RIGHT:
            case KEYCODE_DPAD_CENTER:case KEYCODE_HOME:case KEYCODE_BACK:case KEYCODE_MEDIA_PLAY_PAUSE:
            case KEYCODE_MEDIA_NEXT:case KEYCODE_MEDIA_PREVIOUS:case KEYCODE_MEDIA_STOP:return (features&KEY)!=0;
            default:return false;
        }
    }
    synchronized RemoteMessage key(RemoteKeyCode key)throws IOException{
        if(!supports(key))throw new IOException("Unsupported key");
        return RemoteMessage.newBuilder().setRemoteKeyInject(RemoteKeyInject.newBuilder()
                .setKeyCode(key).setDirection(RemoteDirection.SHORT)).build();
    }
}
