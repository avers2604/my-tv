package io.github.avers2604.mytv.connect;

import java.io.IOException;
import remote.Remotemessage.*;

/** Minimal native Remote v2 negotiation, only keys and supported power/volume features. */
final class NativeRemoteProtocol {
    static final int PING=1, KEY=2, IME=4, POWER=32, VOLUME=64, APP_LINK=512;
    static final int OFFERED=PING|KEY|IME|POWER|VOLUME|APP_LINK;
    private final NativeImeState ime=new NativeImeState();
    private int features;
    private boolean configured, ready;

    synchronized RemoteMessage handle(RemoteMessage incoming)throws IOException{
        if(incoming.hasRemoteError())throw new IOException("TV reported a protocol error");
        if(incoming.hasRemoteConfigure()){
            features=incoming.getRemoteConfigure().getCode1()&OFFERED;
            if((features&KEY)==0)throw new IOException("TV key feature unavailable");
            configured=true;ready=false;ime.reset();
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
            if(!incoming.getRemoteStart().getStarted())ime.reset();
        }
        if((features&IME)!=0&&configured)ime.receive(incoming);
        return null;
    }
    synchronized boolean ready(){return ready;}
    synchronized boolean supportsIme(){return ready&&(features&IME)!=0;}
    synchronized long imeSnapshot(){return supportsIme()?ime.snapshot():-1;}
    synchronized RemoteMessage text(long ticket,String text)throws IOException{
        if(!supportsIme())throw new IOException("IME unsupported");
        return ime.insert(ticket,text);
    }
    synchronized boolean supportsApps(){return ready&&(features&APP_LINK)!=0;}
    synchronized RemoteMessage app(String pkg)throws IOException{
        String link=NativeAppShortcut.link(pkg);
        if(!supportsApps()||link==null)throw new IOException("App launch unavailable");
        ime.reset();
        return RemoteMessage.newBuilder().setRemoteAppLinkLaunchRequest(
            RemoteAppLinkLaunchRequest.newBuilder().setAppLink(link)).build();
    }
    synchronized boolean supports(RemoteKeyCode key){
        if(!ready||key==null)return false;
        switch(key){
            case KEYCODE_POWER:return (features&POWER)!=0;
            case KEYCODE_VOLUME_UP:case KEYCODE_VOLUME_DOWN:case KEYCODE_VOLUME_MUTE:return (features&VOLUME)!=0;
            case KEYCODE_DPAD_UP:case KEYCODE_DPAD_DOWN:case KEYCODE_DPAD_LEFT:case KEYCODE_DPAD_RIGHT:
            case KEYCODE_DPAD_CENTER:case KEYCODE_HOME:case KEYCODE_BACK:case KEYCODE_MEDIA_PLAY_PAUSE:
            case KEYCODE_MEDIA_NEXT:case KEYCODE_MEDIA_PREVIOUS:case KEYCODE_MEDIA_STOP:
            case KEYCODE_MEDIA_REWIND:case KEYCODE_MEDIA_FAST_FORWARD:
            case KEYCODE_CHANNEL_UP:case KEYCODE_CHANNEL_DOWN:case KEYCODE_TV_INPUT:
            case KEYCODE_TV_INPUT_HDMI_1:case KEYCODE_TV_INPUT_HDMI_2:
            case KEYCODE_TV_INPUT_HDMI_3:case KEYCODE_TV_INPUT_HDMI_4:
            case KEYCODE_0:case KEYCODE_1:case KEYCODE_2:case KEYCODE_3:case KEYCODE_4:
            case KEYCODE_5:case KEYCODE_6:case KEYCODE_7:case KEYCODE_8:case KEYCODE_9:
                return (features&KEY)!=0;
            default:return false;
        }
    }
    synchronized boolean supportsHold(RemoteKeyCode key){
        if(!supports(key))return false;
        switch(key){
            case KEYCODE_DPAD_UP:case KEYCODE_DPAD_DOWN:case KEYCODE_DPAD_LEFT:case KEYCODE_DPAD_RIGHT:
            case KEYCODE_DPAD_CENTER:case KEYCODE_VOLUME_UP:case KEYCODE_VOLUME_DOWN:
                return true;
            default:return false;
        }
    }
    synchronized RemoteMessage key(RemoteKeyCode key)throws IOException{
        return key(key,RemoteDirection.SHORT);
    }
    synchronized RemoteMessage key(RemoteKeyCode key,RemoteDirection direction)throws IOException{
        if(!supports(key)||direction==null||(direction!=RemoteDirection.SHORT&&
            (!(direction==RemoteDirection.START_LONG||direction==RemoteDirection.END_LONG)||!supportsHold(key))))
            throw new IOException("Unsupported key or direction");
        // A local navigation or other key may change focus. Require a fresh field observation.
        if(key!=RemoteKeyCode.KEYCODE_VOLUME_UP&&key!=RemoteKeyCode.KEYCODE_VOLUME_DOWN&&key!=RemoteKeyCode.KEYCODE_VOLUME_MUTE)ime.reset();
        return RemoteMessage.newBuilder().setRemoteKeyInject(RemoteKeyInject.newBuilder()
                .setKeyCode(key).setDirection(direction)).build();
    }
}
