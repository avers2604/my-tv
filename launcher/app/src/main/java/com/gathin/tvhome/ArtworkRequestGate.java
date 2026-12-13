package com.gathin.tvhome;

/** Main-thread request identity, including an A -> B -> A focus sequence. */
final class ArtworkRequestGate {
    private long revision;
    private String key;
    long request(String selected){key=selected;return ++revision;}
    void invalidate(){key=null;revision++;}
    boolean requested(String selected){return key!=null&&key.equals(selected);}
    boolean current(long ticket){return key!=null&&revision==ticket;}
}
