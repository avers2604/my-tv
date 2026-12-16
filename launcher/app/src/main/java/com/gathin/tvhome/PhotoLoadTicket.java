package com.gathin.tvhome;

import java.util.concurrent.CancellationException;

/** Main-thread cancellation token observed by the photo preparation worker. */
final class PhotoLoadTicket {
    private volatile boolean cancelled,memoryReduced,natureDisabled;
    private final PhotoLoadTiming timing;
    private final PhotoBackendStats backends;
    PhotoLoadTicket(){this(false);}
    PhotoLoadTicket(boolean measure){timing=measure?new PhotoLoadTiming(System.nanoTime()):null;backends=measure?new PhotoBackendStats():null;}
    long startStage(){return timing==null?0:System.nanoTime();}
    void finishStage(PhotoLoadTiming.Stage stage,long start){if(timing!=null)timing.record(stage,System.nanoTime()-start);}
    void recordBackend(PhotoBackendStats.Kind kind,int units,int nativeUnits,boolean requested){if(backends!=null)backends.record(kind,units,nativeUnits,requested);}
    void recordGradeRecovery(){if(backends!=null)backends.recovery();}
    String timingSummary(boolean loaded){return timing==null?null:timing.summary(System.nanoTime(),loaded,cancelled())+" memoryReduced="+memoryReduced+" natureSuppressed="+natureSuppressed()+backends.summary();}
    /** Pressure is monotonic for this request; essential decode/grade may still finish. */
    void reduceMemory(){memoryReduced=true;}
    boolean memoryReduced(){return memoryReduced;}
    /** Renderer fault suppresses nature independently of essential work and memory policy. */
    void disableNature(){natureDisabled=true;}
    boolean natureSuppressed(){return memoryReduced||natureDisabled;}
    void checkOptional(){check();if(natureSuppressed())throw new CancellationException("Optional photo preparation suppressed");}
    void cancel(){cancelled=true;}
    boolean cancelled(){return cancelled;}
    void check(){if(cancelled)throw new CancellationException("Photo request superseded");}
}
