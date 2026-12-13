package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.SharedPreferences;

/** Separate native pairing registry. An address is a lookup hint, not an identity. */
final class NativePairedTv {
    private final SharedPreferences prefs;
    NativePairedTv(Context context){prefs=context.getSharedPreferences("native_remote_pairs_v1",Context.MODE_PRIVATE);}
    String pin(String address){return prefs.getString(address,null);}
    String[] addresses(){
        java.util.List<String> result=new java.util.ArrayList<>();
        for(String address:prefs.getAll().keySet()){
            try{
                if(ConnectProbe.privateAddress(address).getHostAddress().equals(address)
                        &&ConnectIdentity.parse(pin(address))!=null)result.add(address);
            }catch(Exception ignored){}
        }
        java.util.Collections.sort(result);
        return result.toArray(new String[0]);
    }
    boolean save(String address,String pin){
        if(ConnectIdentity.parse(pin)==null)return false;
        String old=pin(address);
        if(old!=null&&!old.equals(pin))return false;
        if(old==null&&prefs.getAll().size()>=8)return false;
        return prefs.edit().putString(address,pin).commit();
    }
    boolean forget(String address){return prefs.edit().remove(address).commit();}
}
