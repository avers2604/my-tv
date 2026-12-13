package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.SharedPreferences;

final class RemoteTileStore {
    private final Context context;
    private final SharedPreferences prefs;
    RemoteTileStore(Context context){
        this.context=context;
        prefs=context.getSharedPreferences("remote_tile_target_v1",Context.MODE_PRIVATE);
    }
    RemoteWidgetTarget selected(){
        return RemoteTilePolicy.verified(prefs.getString("target",null),new NativePairedTv(context)::pin);
    }
    boolean select(String address){
        RemoteWidgetTarget target=RemoteWidgetTarget.of(address,new NativePairedTv(context).pin(address));
        return target!=null&&prefs.edit().putString("target",target.encode()).commit();
    }
}
