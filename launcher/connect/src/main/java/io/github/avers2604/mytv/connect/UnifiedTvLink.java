package io.github.avers2604.mytv.connect;

import java.util.List;

/** A user-selected mapping between separately authenticated native and custom identities. */
final class UnifiedTvLink {
    private UnifiedTvLink(){}
    static String canonical(String pin){
        byte[] bytes=ConnectIdentity.parse(pin);
        return bytes==null?null:ConnectIdentity.hex(bytes);
    }
    static SavedTv target(String pin,List<SavedTv> saved){
        String normalized=canonical(pin);
        if(normalized==null||saved==null)return null;
        for(SavedTv tv:saved)if(normalized.equals(tv.pin))return tv;
        return null;
    }
}
