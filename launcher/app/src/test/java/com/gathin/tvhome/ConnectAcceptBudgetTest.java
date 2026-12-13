package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class ConnectAcceptBudgetTest {
    @Test public void limitsBurstAndResetsAfterWindow(){
        ConnectAcceptBudget b=new ConnectAcceptBudget();
        for(int i=0;i<12;i++)assertTrue(b.accept(0));
        assertFalse(b.accept(0));
        assertEquals(1L,b.delay(59999));
        assertFalse(b.accept(59999));
        assertTrue(b.accept(60000));
    }
    @Test public void idleDoesNotConsumeBudget(){
        ConnectAcceptBudget b=new ConnectAcceptBudget();
        assertEquals(0,b.delay(10));
        assertEquals(0,b.delay(100000));
        for(int i=0;i<12;i++)assertTrue(b.accept(100000));
        assertEquals(60000,b.delay(100000));
    }
}
