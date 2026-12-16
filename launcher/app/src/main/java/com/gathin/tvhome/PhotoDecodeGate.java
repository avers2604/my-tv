package com.gathin.tvhome;

/** Process-wide single preparation slot; no queued tasks or blocking waits. */
final class PhotoDecodeGate {
    private Lease owner;
    synchronized Lease tryAcquire(){
        if(owner!=null)return null;
        owner=new Lease(this);
        return owner;
    }
    private synchronized void release(Lease lease){
        if(owner==lease)owner=null;
    }
    static final class Lease implements AutoCloseable {
        private final PhotoDecodeGate gate;
        private Lease(PhotoDecodeGate gate){this.gate=gate;}
        @Override public void close(){gate.release(this);}
    }
}
