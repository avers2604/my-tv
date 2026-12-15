package com.gathin.tvhome;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoLoadTicketTest {
    @Test public void cancellationIsVisibleToWorker() throws Exception{
        PhotoLoadTicket ticket=new PhotoLoadTicket();
        CountDownLatch ready=new CountDownLatch(1);
        AtomicBoolean observed=new AtomicBoolean();
        Thread worker=new Thread(()->{
            ready.countDown();
            try{
                long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(2);
                while(System.nanoTime()<until){ticket.check();Thread.yield();}
            }catch(CancellationException cancelled){observed.set(true);}
        });
        worker.start();
        try{assertTrue(ready.await(2,TimeUnit.SECONDS));ticket.cancel();ticket.cancel();}
        finally{ticket.cancel();worker.join(3000);}
        assertTrue(observed.get());assertFalse(worker.isAlive());
        assertTrue(ticket.cancelled());
        new PhotoLoadTicket().check();
    }
    @Test public void cancelledGradeReleasesPartialFrameWithoutDecodingReplacement(){
        PhotoLoadTicket ticket=new PhotoLoadTicket();
        AtomicBoolean discarded=new AtomicBoolean();
        Object result=PhotoGradeTransaction.apply(new Object(),frame->{ticket.cancel();ticket.check();},
            frame->discarded.set(true),()->{if(ticket.cancelled())return null;throw new AssertionError();});
        assertNull(result);assertTrue(discarded.get());
    }
}
