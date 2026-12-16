package com.gathin.tvhome;

import java.util.concurrent.CancellationException;

/** Main-thread cancellation token observed by the photo preparation worker. */
final class PhotoLoadTicket {
    private volatile boolean cancelled,memoryReduced;
    private final PhotoLoadTiming timing;
    PhotoLoadTicket(){this(false);}
    PhotoLoadTicket(boolean measure){timing=measure?new PhotoLoadTiming(System.nanoTime()):null;}
    long startStage(){return timing==null?0:System.nanoTime();}
    void finishStage(PhotoLoadTiming.Stage stage,long start){if(timing!=null)timing.record(stage,System.nanoTime()-start);}
    String timingSummary(boolean loaded){return timing==null?null:timing.summary(System.nanoTime(),loaded,cancelled())+" memoryReduced="+memoryReduced;}
    /** Pressure is monotonic for this request; essential decode/grade may still finish. */
    void reduceMemory(){memoryReduced=true;}
    boolean memoryReduced(){return memoryReduced;}
    void checkOptional(){check();if(memoryReduced)throw new CancellationException("Optional photo preparation suppressed");}
    void cancel(){cancelled=true;}
    boolean cancelled(){return cancelled;}
    void check(){if(cancelled)throw new CancellationException("Photo request superseded");}
}
