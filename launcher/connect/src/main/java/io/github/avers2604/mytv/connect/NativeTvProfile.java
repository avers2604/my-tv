package io.github.avers2604.mytv.connect;

import remote.Remotemessage.RemoteKeyCode;

/** Display preferences only; never alters pairing, network routing or automatic actions. */
final class NativeTvProfile {
    enum Shortcut {
        NONE(null),HDMI1(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_1),
        HDMI2(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_2),HDMI3(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_3),
        HDMI4(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_4),SOURCE(RemoteKeyCode.KEYCODE_TV_INPUT),
        HOME(RemoteKeyCode.KEYCODE_HOME),BACK(RemoteKeyCode.KEYCODE_BACK),
        PLAY(RemoteKeyCode.KEYCODE_MEDIA_PLAY_PAUSE),MUTE(RemoteKeyCode.KEYCODE_VOLUME_MUTE),
        CHANNEL_UP(RemoteKeyCode.KEYCODE_CHANNEL_UP),CHANNEL_DOWN(RemoteKeyCode.KEYCODE_CHANNEL_DOWN);
        final RemoteKeyCode key;
        Shortcut(RemoteKeyCode key){this.key=key;}
        static Shortcut parse(String value){
            for(Shortcut s:values())if(s.name().equals(value))return s;
            return null;
        }
    }
    final String name;
    final Shortcut first,second,third;
    private NativeTvProfile(String name,Shortcut first,Shortcut second,Shortcut third){
        this.name=name;this.first=first;this.second=second;this.third=third;
    }
    static NativeTvProfile of(String name,Shortcut first,Shortcut second,Shortcut third){
        if(name==null||first==null||second==null||third==null)return null;
        name=name.trim();
        if(name.length()>40||name.contains("|")||name.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}].*"))return null;
        return new NativeTvProfile(name,first,second,third);
    }
    static NativeTvProfile defaults(){return of("",Shortcut.NONE,Shortcut.NONE,Shortcut.NONE);}
    static NativeTvProfile decode(String record){
        if(record==null||record.length()>100)return defaults();
        String[] parts=record.split("\\|",-1);
        if(parts.length!=4)return defaults();
        NativeTvProfile result=of(parts[0],Shortcut.parse(parts[1]),Shortcut.parse(parts[2]),Shortcut.parse(parts[3]));
        return result==null?defaults():result;
    }
    String encode(){return name+"|"+first.name()+"|"+second.name()+"|"+third.name();}
}
