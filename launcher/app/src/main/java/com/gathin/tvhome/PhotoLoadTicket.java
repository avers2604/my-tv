package com.gathin.tvhome;

import java.util.concurrent.CancellationException;

/** Main-thread cancellation token observed by the photo preparation worker. */
final class PhotoLoadTicket {
    private volatile boolean cancelled;
    void cancel(){cancelled=true;}
    boolean cancelled(){return cancelled;}
    void check(){if(cancelled)throw new CancellationException("Photo request superseded");}
}
