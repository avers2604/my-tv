package com.gathin.tvhome;

/** One opt-in worker request, fixed storage; no per-frame instrumentation. */
final class PhotoLoadTiming {
    enum Stage { MASTER, DECODE, MASK, PATCH, GRADE, NATURE, OTHER_DETAIL, SKY }
    private final long started;
    private final long[] nanos=new long[Stage.values().length];
    private final int[] calls=new int[nanos.length];
    PhotoLoadTiming(long started){this.started=started;}
    void record(Stage stage,long elapsed){
        if(elapsed<0)return;
        int i=stage.ordinal();nanos[i]+=elapsed;calls[i]++;
    }
    String summary(long now,boolean loaded,boolean cancelled){
        StringBuilder s=new StringBuilder("outcome=").append(cancelled?"cancelled":loaded?"prepared":"unavailable")
            .append(" totalMs=").append(Math.max(0,now-started)/1_000_000.0);
        for(Stage stage:Stage.values()){
            int i=stage.ordinal();
            s.append(' ').append(stage.name()).append("Ms=").append(nanos[i]/1_000_000.0)
                .append(" calls=").append(calls[i]);
        }
        return s.toString();
    }
}
