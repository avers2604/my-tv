package com.gathin.tvhome;

/** Process-local bounded diagnostic ring. Never stores arbitrary messages, paths or stack traces. */
final class AmbientFaultHistory {
    enum Component {PHOTO_BASE,PHOTO_NATURE,SCENE,HOME_STARTUP}
    enum Kind {RUNTIME,MEMORY,RECOVERY}
    static final AmbientFaultHistory LOCAL=new AmbientFaultHistory();
    static final class Entry {
        final long timestampMs;
        final Component component;
        final Kind kind;
        Entry(long timestampMs,Component component,Kind kind){
            this.timestampMs=timestampMs;this.component=component;this.kind=kind;
        }
    }
    private final Entry[] ring=new Entry[16];
    private int next,count;
    synchronized void record(long timestampMs,Component component,Kind kind){
        if(component==null||kind==null)return;
        ring[next]=new Entry(Math.max(0,timestampMs),component,kind);
        next=(next+1)%ring.length;count=Math.min(ring.length,count+1);
    }
    synchronized Entry[] entries(){
        Entry[] result=new Entry[count];
        for(int i=0;i<count;i++)result[i]=ring[(next-count+i+ring.length)%ring.length];
        return result;
    }
    synchronized void clear(){java.util.Arrays.fill(ring,null);next=count=0;}
}
