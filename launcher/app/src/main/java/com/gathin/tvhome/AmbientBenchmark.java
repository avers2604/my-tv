package com.gathin.tvhome;

/** Last explicitly requested benchmark, held in memory. Summary is also written to local logcat on completion; no transmission. */
final class AmbientBenchmark {
    private AmbientBenchmark(){}
    static volatile Report last;
    static final class Report {
        final String scene,backend;
        final boolean weak;
        final int width,height;
        final long heapMiB,totalRamMiB;
        final AmbientFrameStats.Result stats;
        final AmbientDiagnostics.Result diagnostics;
        Report(String scene,String backend,boolean weak,int width,int height,long heapMiB,long totalRamMiB,AmbientFrameStats.Result stats){
            this(scene,backend,weak,width,height,heapMiB,totalRamMiB,stats,null);
        }
        Report(String scene,String backend,boolean weak,int width,int height,long heapMiB,long totalRamMiB,AmbientFrameStats.Result stats,AmbientDiagnostics.Result diagnostics){
            this.scene=scene;this.backend=backend;this.weak=weak;this.width=width;this.height=height;
            this.heapMiB=heapMiB;this.totalRamMiB=totalRamMiB;this.stats=stats;this.diagnostics=diagnostics;
        }
    }
}
