package com.gathin.tvhome;

/** Main-thread controller. CPU recording time and delivery cadence are load proxies, not GPU timings. */
final class AmbientAdaptiveQuality {
    private static final int[] PERIODS={33,50,66,100,200};
    private final int baseline;
    private int tier,floor,bad,good,thermalFloor;
    private long healthySince=-1;
    AmbientAdaptiveQuality(boolean weak){baseline=weak?2:0;tier=floor=baseline;}
    int tier(){return tier;}
    int periodMs(){return PERIODS[tier];}
    boolean reduced(){return tier>=2;}
    boolean expensive(){return tier<3;}
    int detailCount(int count){
        if(count<=0)return 0;
        int divisor=tier>=3?3:tier>=2?2:1;
        return Math.max(1,(count+divisor-1)/divisor);
    }
    void breakSequence(){bad=good=0;healthySince=-1;}
    /** Android thermal statuses: 0 none, 1 light, 2 moderate, 3 severe, 4+ critical. */
    void conditions(int thermal,boolean saver,boolean lowMemory){
        // An unavailable reading must not be interpreted as a cooled device.
        if(thermal>=0&&thermal<=6)thermalFloor=Math.min(4,thermal);
        int next=Math.max(baseline,Math.max(thermalFloor,(saver||lowMemory)?2:0));
        if(next!=floor){floor=next;breakSequence();}
        if(tier<floor){tier=floor;breakSequence();}
    }
    /** Ignore discontinuities; do not treat focus loss or suspend as evidence of renderer load. */
    void record(long nowMs,long drawNs,long intervalMs){
        if(nowMs<0||drawNs<0||intervalMs<=0||intervalMs>500){breakSequence();return;}
        int period=periodMs();
        boolean overloaded=drawNs>period*800_000L||intervalMs>period*1.50;
        // Recovery uses the next faster tier's budget, not the current slower budget.
        int faster=PERIODS[Math.max(floor,tier-1)];
        boolean healthy=drawNs<faster*400_000L&&intervalMs<=period*1.20;
        if(overloaded){
            good=0;healthySince=-1;
            if(++bad>=12&&tier<PERIODS.length-1){tier++;breakSequence();}
        }else{
            bad=0;
            if(healthy&&tier>floor){
                if(healthySince<0)healthySince=nowMs;
                if(++good>=120&&nowMs-healthySince>=20_000){tier--;breakSequence();}
            }else{good=0;healthySince=-1;}
        }
    }
}
