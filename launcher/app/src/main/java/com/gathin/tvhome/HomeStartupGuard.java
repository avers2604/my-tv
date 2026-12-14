package com.gathin.tvhome;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;

/** Device-local journal for the optional Home live backdrop, never the default HOME assignment. */
final class HomeStartupGuard {
    private static final String JOURNAL="home_live_startup_journal";
    private final Context context;
    private final SharedPreferences journal;
    private long started;
    HomeStartupGuard(Context context){
        this.context=context.getApplicationContext();
        SharedPreferences opened=null;
        try{opened=this.context.getSharedPreferences(JOURNAL,Context.MODE_PRIVATE);}
        catch(RuntimeException unavailable){}
        journal=opened;
    }
    boolean begin(){
        if(journal==null)return true;
        try{
            int oldPid=journal.getInt("pid",0),pid=Process.myPid();
            long oldStart=journal.getLong("start",0),now=System.currentTimeMillis();
            int streak=journal.getInt("streak",0);
            long exit=0;
            boolean confirmed=false;
            if(oldPid>0&&oldPid!=pid&&oldStart>0&&now>=oldStart&&now-oldStart<=HomeStartupPolicy.WINDOW_MS){
                ActivityManager manager=context.getSystemService(ActivityManager.class);
                if(manager!=null){
                    for(ApplicationExitInfo info:manager.getHistoricalProcessExitReasons(context.getPackageName(),oldPid,8)){
                        if(info.getPid()!=oldPid||!context.getPackageName().equals(info.getProcessName()))continue;
                        if(info.getTimestamp()<oldStart||info.getTimestamp()>now)continue;
                        int reason=info.getReason();
                        if(reason==ApplicationExitInfo.REASON_CRASH||reason==ApplicationExitInfo.REASON_CRASH_NATIVE
                                ||reason==ApplicationExitInfo.REASON_ANR){
                            confirmed=true;exit=info.getTimestamp();break;
                        }
                    }
                }
            }
            int next=HomeStartupPolicy.next(streak,oldPid,oldStart,pid,now,confirmed,exit);
            if(HomeStartupPolicy.blocked(next)){
                enableSafeMode();
                journal.edit().clear().commit();
                return false;
            }
            if(journal.edit().putInt("pid",pid).putLong("start",now).putInt("streak",next).commit())started=now;
        }catch(RuntimeException unavailable){
            // Missing exit history is not proof of a crash. Keep ordinary startup available.
        }
        return true;
    }
    void complete(){
        if(started==0)return;
        long token=started;started=0;
        try{
            if(journal.getInt("pid",0)==Process.myPid()&&journal.getLong("start",0)==token)
                journal.edit().clear().apply();
        }catch(RuntimeException unavailable){}
    }
    void enableSafeMode(){
        try{
            context.getSharedPreferences(Config.SETTINGS_NAME,Context.MODE_PRIVATE)
                .edit().putBoolean(AmbientSafety.KEY,true).commit();
        }catch(RuntimeException unavailable){}
        AmbientFaultReporter.report(context,AmbientFaultHistory.Component.HOME_STARTUP,null);
        android.util.Log.w("MyTvAmbientSafe","Home live backdrop startup disabled");
    }
}
