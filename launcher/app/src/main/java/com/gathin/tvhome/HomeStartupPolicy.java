package com.gathin.tvhome;

/** Count only recent incomplete starts with a matching OS-reported crash/ANR. */
final class HomeStartupPolicy {
    static final long WINDOW_MS=600_000L,STABLE_MS=20_000L;
    private HomeStartupPolicy(){}
    static int next(int previous,int oldPid,long start,int pid,long now,boolean confirmed,long exit){
        if(oldPid<=0||pid<=0||start<=0||now<start||now-start>WINDOW_MS)return 0;
        int streak=Math.max(0,Math.min(2,previous));
        if(oldPid==pid)return streak;
        if(!confirmed||exit<start||exit>now)return 0;
        return Math.min(2,streak+1);
    }
    static boolean blocked(int streak){return streak>=2;}
}
