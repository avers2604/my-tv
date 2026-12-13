package com.gathin.tvhome;

import java.util.Arrays;

/** On-demand, bounded CPU recording statistics; not GPU presentation FPS. */
final class AmbientFrameStats {
    private static final int CAPACITY=600;
    private final long[] drawNs=new long[CAPACITY];
    private int count,intervals;
    private long previous=-1,intervalTotal,total;
    boolean full(){return count>=CAPACITY;}
    void breakSequence(){previous=-1;}
    void record(long start,long duration){
        if(full()||start<0||duration<0)return;
        if(previous>=0&&start>previous){intervalTotal+=start-previous;intervals++;}
        previous=start;drawNs[count++]=duration;total+=duration;
    }
    Result result(){
        if(count==0)return new Result(0,0,0,0);
        long[] sorted=Arrays.copyOf(drawNs,count);Arrays.sort(sorted);
        return new Result(count,intervalTotal>0?intervals*1e9/intervalTotal:0,
            total/(count*1e6),sorted[(int)Math.ceil(count*.95)-1]/1e6);
    }
    static long delay(long period,long elapsed){return Math.max(1,period-Math.max(0,elapsed));}
    static final class Result {
        final int frames;final double drawsPerSecond,meanMs,p95Ms;
        Result(int frames,double drawsPerSecond,double meanMs,double p95Ms){
            this.frames=frames;this.drawsPerSecond=drawsPerSecond;this.meanMs=meanMs;this.p95Ms=p95Ms;
        }
    }
}
