package com.gathin.tvhome;

/** Opt-in session counters, fixed storage regardless of test duration. Main thread only. */
final class AmbientDiagnostics {
    private static final int CAP=32,OVERFLOW=1001;
    private final long[] histogram=new long[OVERFLOW+1],tierFrames=new long[5];
    private final long[] transitionTime=new long[CAP];
    private final int[] from=new int[CAP],to=new int[CAP];
    private long frames,intervals,activeMs,targetMs,changes,sceneChanges,stallIntervals,stallMs,firstTime=-1;
    private int lastTier=-1,maxThermal=-1;
    private String lastScene;
    private double totalDrawMs;
    private boolean discontinuity=true;
    private long samples,saverSamples,lowMemorySamples,firstJava=-1,lastJava=-1,peakJava=-1,
        firstNative=-1,lastNative=-1,peakNative=-1,minAvailable=-1;
    void breakSequence(){discontinuity=true;}
    void frame(long now,long interval,long drawNs,int tier,int period,String scene){
        if(now<0||drawNs<0||tier<0||tier>=tierFrames.length||period<=0)return;
        if(firstTime<0)firstTime=now;
        if(lastTier>=0&&lastTier!=tier){
            int k=(int)(changes%CAP);transitionTime[k]=Math.max(0,now-firstTime);
            from[k]=lastTier;to[k]=tier;changes++;
        }
        if(lastScene!=null&&!lastScene.equals(scene))sceneChanges++;
        lastScene=scene;lastTier=tier;
        frames++;tierFrames[tier]++;totalDrawMs+=drawNs/1e6;
        int bucket=(int)Math.min(OVERFLOW,Math.ceil(drawNs/1e6));histogram[bucket]++;
        if(!discontinuity&&interval>0){
            if(interval<=500){intervals++;activeMs+=interval;targetMs+=period;}
            else {stallIntervals++;stallMs+=interval;}
        }
        discontinuity=false;
    }
    void memory(long javaKiB,long nativeKiB,long availableKiB,int thermal,boolean saver,boolean lowMemory){
        samples++;if(saver)saverSamples++;if(lowMemory)lowMemorySamples++;
        if(javaKiB>=0){if(firstJava<0)firstJava=javaKiB;lastJava=javaKiB;peakJava=Math.max(peakJava,javaKiB);}
        if(nativeKiB>=0){if(firstNative<0)firstNative=nativeKiB;lastNative=nativeKiB;peakNative=Math.max(peakNative,nativeKiB);}
        if(availableKiB>=0)minAvailable=minAvailable<0?availableKiB:Math.min(minAvailable,availableKiB);
        if(thermal>=0&&thermal<=6)maxThermal=Math.max(maxThermal,thermal);
    }
    Result result(){
        int n=(int)Math.min(changes,CAP);String[] history=new String[n];
        for(int i=0;i<n;i++){
            int k=(int)((changes-n+i)%CAP);
            history[i]=transitionTime[k]+"ms "+from[k]+"->"+to[k];
        }
        long rank=(long)Math.ceil(frames*.95),sum=0;int p95=0;
        if(frames>0)for(int i=0;i<histogram.length;i++){sum+=histogram[i];if(sum>=rank){p95=i;break;}}
        return new Result(frames,intervals,activeMs,targetMs,totalDrawMs,p95,tierFrames.clone(),changes,sceneChanges,
            history,stallIntervals,stallMs,samples,firstJava,lastJava,peakJava,firstNative,lastNative,peakNative,minAvailable,maxThermal,saverSamples,lowMemorySamples);
    }
    static final class Result {
        final long frames,intervals,activeMs,targetMs,changes,sceneChanges,stallIntervals,stallMs,samples,firstJavaKiB,lastJavaKiB,peakJavaKiB,
            firstNativeKiB,lastNativeKiB,peakNativeKiB,minAvailableKiB,saverSamples,lowMemorySamples;
        final double totalDrawMs;
        final int p95,maxThermal;
        final long[] tierFrames;
        final String[] transitions;
        Result(long frames,long intervals,long activeMs,long targetMs,double totalDrawMs,int p95,long[] tierFrames,
               long changes,long sceneChanges,String[] transitions,long stallIntervals,long stallMs,long samples,long firstJavaKiB,long lastJavaKiB,long peakJavaKiB,
               long firstNativeKiB,long lastNativeKiB,long peakNativeKiB,long minAvailableKiB,int maxThermal,long saverSamples,long lowMemorySamples){
            this.frames=frames;this.intervals=intervals;this.activeMs=activeMs;this.targetMs=targetMs;this.totalDrawMs=totalDrawMs;
            this.p95=p95;this.tierFrames=tierFrames;this.changes=changes;this.sceneChanges=sceneChanges;this.transitions=transitions;
            this.stallIntervals=stallIntervals;this.stallMs=stallMs;this.samples=samples;this.firstJavaKiB=firstJavaKiB;this.lastJavaKiB=lastJavaKiB;this.peakJavaKiB=peakJavaKiB;
            this.firstNativeKiB=firstNativeKiB;this.lastNativeKiB=lastNativeKiB;this.peakNativeKiB=peakNativeKiB;
            this.minAvailableKiB=minAvailableKiB;this.maxThermal=maxThermal;this.saverSamples=saverSamples;this.lowMemorySamples=lowMemorySamples;
        }
        double drawsPerSecond(){return activeMs>0?intervals*1000.0/activeMs:0;}
        double targetDrawsPerSecond(){return targetMs>0?intervals*1000.0/targetMs:0;}
        double meanMs(){return frames>0?totalDrawMs/frames:0;}
        int p95UpperMs(){return p95;}
        String summary(){
            return "frames="+frames+" activeIntervalMs="+activeMs+" stallIntervals="+stallIntervals+" stallMs="+stallMs+" regularDrawHz="+drawsPerSecond()+" targetHz="+targetDrawsPerSecond()
                +" meanCpuMs="+meanMs()+" p95CpuMs="+(p95==OVERFLOW?">1000":Integer.toString(p95))
                +" tierFrames="+java.util.Arrays.toString(tierFrames)+" transitions="+changes+" sceneChanges="+sceneChanges
                +" memorySamples="+samples+" javaKiB(first,last,peak)="+firstJavaKiB+","+lastJavaKiB+","+peakJavaKiB
                +" nativeKiB(first,last,peak)="+firstNativeKiB+","+lastNativeKiB+","+peakNativeKiB
                +" minAvailableKiB="+minAvailableKiB+" maxThermal="+maxThermal+" saverSamples="+saverSamples+" lowMemorySamples="+lowMemorySamples
                +" recentTransitions="+java.util.Arrays.toString(transitions);
        }
    }
}
