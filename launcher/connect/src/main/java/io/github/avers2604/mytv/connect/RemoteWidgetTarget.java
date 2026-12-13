package io.github.avers2604.mytv.connect;

import java.util.UUID;

/** Widget target is a locally selected address and exact paired certificate, with a binding nonce. */
final class RemoteWidgetTarget {
    final String address,pin,nonce;
    private RemoteWidgetTarget(String address,String pin,String nonce){this.address=address;this.pin=pin;this.nonce=nonce;}
    static RemoteWidgetTarget of(String address,String pin){
        return decode(address+"|"+pin+"|"+UUID.randomUUID());
    }
    static RemoteWidgetTarget decode(String record){
        if(record==null||record.length()>120)return null;
        String[] parts=record.split("\\|",-1);
        if(parts.length!=3||ConnectIdentity.parse(parts[1])==null||
            !parts[2].matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))return null;
        try{
            if(!parts[0].equals(ConnectProbe.privateAddress(parts[0]).getHostAddress()))return null;
        }catch(Exception invalid){return null;}
        return new RemoteWidgetTarget(parts[0],ConnectIdentity.hex(ConnectIdentity.parse(parts[1])),parts[2]);
    }
    String encode(){return address+"|"+pin+"|"+nonce;}
    boolean matches(String suppliedNonce,String currentPin){
        byte[] current=ConnectIdentity.parse(currentPin);
        return nonce.equals(suppliedNonce)&&current!=null&&pin.equals(ConnectIdentity.hex(current));
    }
    enum Action {
        REMOTE,UP,DOWN,MUTE;
        static Action parse(String value){
            if(value==null)return null;
            for(Action action:values())if(action.name().equals(value))return action;
            return null;
        }
    }
}
