package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class DockBlurTest {
    @Test public void actualTwoDimensionalBlur() {
        int[] p={0xff000000,0xff000000,0xff000000,0xff000000,0xffffffff,0xff000000,0xff000000,0xff000000,0xff000000};
        DockBlur.apply(p,new int[9],3,3,1);
        for(int v:p) assertEquals(0xff1c1c1c,v);
    }
    @Test public void uniformColorAndClampedEdges() {
        int[] p={0xff0a141e,0xff0a141e};
        DockBlur.apply(p,new int[2],2,1,2);
        assertArrayEquals(new int[]{0xff0a141e,0xff0a141e},p);
    }
    @Test public void rejectsAliasingAndOversize() {
        int[] p=new int[2];
        try { DockBlur.apply(p,p,2,1,2); fail(); } catch(IllegalArgumentException expected) {}
        try { DockBlur.apply(new int[193],new int[193],193,1,2); fail(); } catch(IllegalArgumentException expected) {}
    }
}
