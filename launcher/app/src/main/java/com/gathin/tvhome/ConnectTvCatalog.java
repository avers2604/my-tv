package com.gathin.tvhome;

import android.content.*;
import android.content.pm.*;
import io.github.avers2604.mytv.protocol.ConnectCatalog;
import java.util.*;

/** Only normal exported, enabled Leanback launcher entries visible to My TV. */
final class ConnectTvCatalog {
    private ConnectTvCatalog(){}
    static List<ConnectCatalog.Entry> list(Context context){
        Map<String,ConnectCatalog.Entry> entries=new TreeMap<>();
        PackageManager pm=context.getPackageManager();
        try{
            for(ResolveInfo info:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),0)){
                if(info.activityInfo==null)continue;
                String pkg=info.activityInfo.packageName;
                if(pkg==null||pkg.equals(context.getPackageName())||entries.containsKey(pkg))continue;
                if(intent(context,pkg)==null)continue;
                CharSequence raw=info.loadLabel(pm);
                String label=raw==null?pkg:raw.toString().replaceAll("[\\p{C}\\p{Zl}\\p{Zp}]"," ").trim();
                if(label.length()>80)label=label.substring(0,80).trim();
                ConnectCatalog.Entry item=ConnectCatalog.Entry.of(pkg,label);
                if(item==null)item=ConnectCatalog.Entry.of(pkg,pkg.substring(0,Math.min(80,pkg.length())));
                if(item!=null)entries.put(pkg,item);
                // Bound the collected inventory and memory even on unusual firmware.
                if(entries.size()>=ConnectCatalog.LIMIT)break;
            }
        }catch(RuntimeException unavailable){/* Return only successfully inspected entries. */}
        List<ConnectCatalog.Entry> list=new ArrayList<>(entries.values());
        list.sort(Comparator.comparing((ConnectCatalog.Entry e)->e.label,String.CASE_INSENSITIVE_ORDER).thenComparing(e->e.pkg));
        return list;
    }
    private static Intent intent(Context context,String pkg){
        if(!ConnectCatalog.validPackage(pkg)||pkg.equals(context.getPackageName()))return null;
        PackageManager pm=context.getPackageManager();
        Intent launch=pm.getLeanbackLaunchIntentForPackage(pkg);
        if(launch==null)return null;
        ResolveInfo result=pm.resolveActivity(launch,0);
        ActivityInfo info=result==null?null:result.activityInfo;
        if(info==null||!pkg.equals(info.packageName)||!info.enabled||!info.exported
            ||(info.permission!=null&&context.checkSelfPermission(info.permission)!=PackageManager.PERMISSION_GRANTED))return null;
        return launch;
    }
    static String open(Context context,ConnectCatalog.Entry entry){
        // No background activity start workaround; never interrupt HDMI or other foreground apps.
        if(!MainActivity.remoteHomeFocused)return "HOME_REQUIRED";
        try{
            Intent launch=intent(context,entry.pkg);
            if(launch==null)return "UNAVAILABLE";
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return "SENT";
        }catch(RuntimeException unavailable){return "UNAVAILABLE";}
    }
}
