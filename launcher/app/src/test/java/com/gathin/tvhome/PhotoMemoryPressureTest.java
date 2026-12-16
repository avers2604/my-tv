package com.gathin.tvhome;

import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoMemoryPressureTest {
    @Test public void pressureStopsOnlyOptionalWork(){
        PhotoLoadTicket ticket=new PhotoLoadTicket(true);
        assertFalse(ticket.memoryReduced());
        ticket.checkOptional();
        ticket.reduceMemory();
        ticket.reduceMemory();
        assertTrue(ticket.memoryReduced());
        assertFalse(ticket.cancelled());
        ticket.check();
        try{ticket.checkOptional();fail("optional work allowed");}
        catch(CancellationException expected){}
        assertTrue(ticket.timingSummary(true).startsWith("outcome=prepared"));
        assertTrue(ticket.timingSummary(true).contains("memoryReduced=true"));
        PhotoLoadTicket next=new PhotoLoadTicket();
        next.checkOptional();
        assertFalse(next.memoryReduced());
    }

    @Test public void workerObservesPressureAndCancellationRemainsIndependent() throws Exception {
        PhotoLoadTicket ticket=new PhotoLoadTicket();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        CountDownLatch started=new CountDownLatch(1);
        try{
            Future<Boolean> result=worker.submit(()->{
                started.countDown();
                long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
                while(!ticket.memoryReduced()&&System.nanoTime()<end)Thread.yield();
                if(!ticket.memoryReduced())return false;
                ticket.check();
                try{ticket.checkOptional();return false;}
                catch(CancellationException expected){return true;}
            });
            assertTrue(started.await(5,TimeUnit.SECONDS));
            ticket.reduceMemory();
            assertTrue(result.get(5,TimeUnit.SECONDS));
            ticket.cancel();
            assertTrue(ticket.cancelled());
            try{ticket.check();fail("essential work after cancellation");}
            catch(CancellationException expected){}
        }finally{worker.shutdownNow();}
    }
}
