package com.gathin.tvhome;

import java.util.Arrays;

/** JankStats callback may run outside UI thread. Copy only primitive values, never FrameData. */
final class HomeFrameStats {
    static final int LIMIT=2400;
    private final long[] uiNs=new long[LIMIT];
    private int frames,jank;
    private long sum;
    private boolean ended;
    synchronized void record(long duration,boolean isJank){
        if(ended||frames>=LIMIT||duration<0||duration>60_000_000_000L)return;
        uiNs[frames++]=duration;sum+=duration;
        if(isJank)jank++;
    }
    synchronized Result finish(){
        ended=true;
        if(frames==0)return new Result(0,0,0,0);
        long[] sorted=Arrays.copyOf(uiNs,frames);Arrays.sort(sorted);
        return new Result(frames,jank,sum/(frames*1e6),sorted[(int)Math.ceil(.95*frames)-1]/1e6);
    }
    static final class Result {
        final int frames,jank;
        final double meanMs,p95Ms;
        Result(int frames,int jank,double meanMs,double p95Ms){
            this.frames=frames;this.jank=jank;this.meanMs=meanMs;this.p95Ms=p95Ms;
        }
    }
}
