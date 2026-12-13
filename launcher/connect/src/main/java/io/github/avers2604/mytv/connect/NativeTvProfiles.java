package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.SharedPreferences;

final class NativeTvProfiles {
    private final Context context;
    private final SharedPreferences prefs;
    NativeTvProfiles(Context context){
        this.context=context;prefs=context.getSharedPreferences("native_tv_profiles_v1",Context.MODE_PRIVATE);
    }
    NativeTvProfile get(String pin){
        String key=UnifiedTvLink.canonical(pin);
        return key==null?NativeTvProfile.defaults():NativeTvProfile.decode(prefs.getString(key,null));
    }
    boolean save(String pin,NativeTvProfile profile){
        String key=UnifiedTvLink.canonical(pin);
        if(key==null||profile==null)return false;
        // Bound stored profile count even if TVs are forgotten and replaced.
        if(!prefs.contains(key)&&prefs.getAll().size()>=32)return false;
        return prefs.edit().putString(key,profile.encode()).commit();
    }
    String label(String address,String pin){
        String name=get(pin).name;
        return name.isEmpty()?address:name;
    }
    String[] labels(String[] addresses){
        NativePairedTv pairs=new NativePairedTv(context);
        String[] labels=new String[addresses.length];
        for(int i=0;i<addresses.length;i++){
            String name=label(addresses[i],pairs.pin(addresses[i]));
            labels[i]=name.equals(addresses[i])?name:name+" · "+addresses[i];
        }
        return labels;
    }
}
