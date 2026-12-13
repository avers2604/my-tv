package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

/** Favorites follow the verified TV certificate, not the current network address. */
final class NativeAppFavorites {
    private final SharedPreferences prefs;
    private final String key;
    NativeAppFavorites(Context context,String pin){
        byte[] bytes=ConnectIdentity.parse(pin);
        if(bytes==null)throw new IllegalArgumentException("Invalid TV pin");
        key=ConnectIdentity.hex(bytes);
        prefs=context.getSharedPreferences("native_app_favorites_v1",Context.MODE_PRIVATE);
    }
    List<NativeAppShortcut> list(){
        Set<String> defaults=new LinkedHashSet<>();
        defaults.add("com.vk.tv|VK Видео");
        defaults.add("org.xbmc.kodi|Kodi");
        defaults.add("com.google.android.youtube.tv|YouTube");
        return NativeAppShortcut.read(prefs.getStringSet(key,defaults));
    }
    void save(Set<String> records){prefs.edit().putStringSet(key,records).apply();}
}
