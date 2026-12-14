package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoGradeTransactionTest {
    private static final class Frame {int value=7;boolean discarded;}
    @Test public void successfulEditReusesFrame(){
        Frame a=new Frame();
        assertSame(a,PhotoGradeTransaction.apply(a,f->f.value=9,f->f.discarded=true,()->{throw new AssertionError();}));
        assertEquals(9,a.value);assertFalse(a.discarded);
    }
    @Test public void failedEditNeverPublishesPartialFrame(){
        for(boolean memory:new boolean[]{false,true}){
            Frame a=new Frame(),replacement=new Frame();
            Frame result=PhotoGradeTransaction.apply(a,f->{f.value=9;if(memory)throw new OutOfMemoryError();else throw new IllegalStateException();},
                f->f.discarded=true,()->{assertTrue(a.discarded);return replacement;});
            assertSame(replacement,result);assertEquals(7,result.value);assertTrue(a.discarded);
        }
    }
    @Test public void failedRecoveryReturnsNoFrame(){
        Frame a=new Frame();
        assertNull(PhotoGradeTransaction.apply(a,f->{throw new IllegalStateException();},f->f.discarded=true,
            ()->{throw new OutOfMemoryError();}));
        assertTrue(a.discarded);
    }
}
