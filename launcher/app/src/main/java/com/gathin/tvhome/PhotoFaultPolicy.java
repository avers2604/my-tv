package com.gathin.tvhome;

/** Latches faults for this photo compositor instance, independently for optional nature overlays. */
final class PhotoFaultPolicy {
    private boolean baseFailed,natureFailed;
    boolean baseAllowed(){return !baseFailed;}
    boolean natureAllowed(){return !baseFailed&&!natureFailed;}
    boolean failBase(){if(baseFailed)return false;baseFailed=true;return true;}
    boolean failNature(){if(natureFailed||baseFailed)return false;natureFailed=true;return true;}
}
