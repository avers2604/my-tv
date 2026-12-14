package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

/** Best-effort private journal. Asynchronous persistence avoids synchronous disk writes on renderer failure. */
final class AmbientFaultReporter {
    private static final String STORE="ambient_fault_history";
    private static final String KEY="events";
    private static boolean loaded;
    private AmbientFaultReporter(){}
    private static SharedPreferences prefs(Context context){
        return context.getApplicationContext().getSharedPreferences(STORE,Context.MODE_PRIVATE);
    }
    private static void load(Context context){
        if(loaded)return;
        loaded=true;
        try{
            for(AmbientFaultCodec.Event e:AmbientFaultCodec.decode(prefs(context).getString(KEY,null)))
                AmbientFaultHistory.LOCAL.record(e.timestampMs,e.component,e.kind);
        }catch(RuntimeException|OutOfMemoryError ignored){}
    }
    private static AmbientFaultCodec.Event[] snapshot(){
        AmbientFaultHistory.Entry[] entries=AmbientFaultHistory.LOCAL.entries();
        AmbientFaultCodec.Event[] events=new AmbientFaultCodec.Event[entries.length];
        for(int i=0;i<entries.length;i++){
            AmbientFaultHistory.Entry e=entries[i];
            events[i]=new AmbientFaultCodec.Event(e.timestampMs,e.component,e.kind);
        }
        return events;
    }
    static synchronized void report(Context context,AmbientFaultHistory.Component component,Throwable failure){
        try{
            load(context);
            AmbientFaultHistory.LOCAL.record(Math.max(1,System.currentTimeMillis()),component,
                failure instanceof OutOfMemoryError?AmbientFaultHistory.Kind.MEMORY:
                failure==null?AmbientFaultHistory.Kind.RECOVERY:AmbientFaultHistory.Kind.RUNTIME);
            prefs(context).edit().putString(KEY,AmbientFaultCodec.encode(snapshot())).apply();
        }catch(RuntimeException|OutOfMemoryError ignored){}
    }
    static synchronized AmbientFaultCodec.Event[] entries(Context context){
        load(context);return snapshot();
    }
    static synchronized void clear(Context context){
        load(context);AmbientFaultHistory.LOCAL.clear();
        try{prefs(context).edit().remove(KEY).apply();}catch(RuntimeException|OutOfMemoryError ignored){}
    }
}
