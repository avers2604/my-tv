package com.gathin.tvhome;

import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoDecodeGateTest {
    @Test public void onlyOneDecodeOrUnpublishedResultOwnsSlot(){
        PhotoDecodeGate gate=new PhotoDecodeGate();
        PhotoDecodeGate.Lease first=gate.tryAcquire();
        assertNotNull(first);
        assertTrue(first.active());
        assertNull(gate.tryAcquire());
        first.close();
        assertFalse(first.active());
        PhotoDecodeGate.Lease next=gate.tryAcquire();
        assertNotNull(next);
        first.close();
        assertTrue(next.active());
        assertNull(gate.tryAcquire());
        next.close();
        assertNotNull(gate.tryAcquire());
    }

    @Test public void workerAndMainThreadCanTransferOwnership() throws Exception {
        PhotoDecodeGate gate=new PhotoDecodeGate();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        try{
            PhotoDecodeGate.Lease lease=worker.submit(gate::tryAcquire).get(5,TimeUnit.SECONDS);
            assertNotNull(lease);
            assertNull(gate.tryAcquire());
            lease.close();
            PhotoDecodeGate.Lease next=worker.submit(gate::tryAcquire).get(5,TimeUnit.SECONDS);
            assertNotNull(next);
            worker.submit(lease::close).get(5,TimeUnit.SECONDS);
            assertNull(gate.tryAcquire());
            next.close();
        }finally{worker.shutdownNow();}
    }

    @Test public void simultaneousRequestsNeverOverlap() throws Exception {
        PhotoDecodeGate gate=new PhotoDecodeGate();
        ExecutorService workers=Executors.newFixedThreadPool(8);
        java.util.concurrent.atomic.AtomicInteger active=new java.util.concurrent.atomic.AtomicInteger();
        try{
            java.util.List<Future<?>> results=new java.util.ArrayList<>();
            for(int i=0;i<8;i++)results.add(workers.submit(()->{
                for(int n=0;n<2000;n++){
                    PhotoDecodeGate.Lease lease=gate.tryAcquire();
                    if(lease==null)continue;
                    try{
                        assertEquals(1,active.incrementAndGet());
                        Thread.yield();
                        assertEquals(1,active.get());
                    }finally{active.decrementAndGet();lease.close();}
                }
            }));
            for(Future<?> result:results)result.get(10,TimeUnit.SECONDS);
            assertEquals(0,active.get());
            assertNotNull(gate.tryAcquire());
        }finally{workers.shutdownNow();}
    }
}
