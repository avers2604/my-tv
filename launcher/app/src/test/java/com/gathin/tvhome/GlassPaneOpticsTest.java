package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class GlassPaneOpticsTest {
    @Test public void fitsDropsIntoEitherPaneAndKeepsLensFootprint(){
        int[] out=new int[4];
        for(int i=0;i<=100;i++)for(float radius:new float[]{.0005f,.002f,.004f,.008f,.016f}){
            float x=i/100f,fit=GlassPaneOptics.fitX(x,radius);
            float left=x<.5f?.015f:.506f,right=x<.5f?.494f:.985f;
            assertTrue(fit-radius>=left&&fit+radius<=right);
            for(float y:new float[]{0,.025f,.5f,.975f,1})for(boolean bead:new boolean[]{false,true}){
                assertTrue(GlassPaneOptics.source(1600,900,fit,y,radius,radius*1.78f,.006f,bead,out));
                assertTrue(out[0]>=Math.ceil(left*1600)&&out[2]<=Math.floor(right*1600));
                assertTrue(out[1]>=Math.ceil(.025f*900)&&out[3]<=Math.floor(.975f*900));
                assertEquals(2*Math.max(2,Math.round(radius*1600*(bead?2.2f:3f))),out[2]-out[0]);
            }
        }
    }
    @Test public void lateralDriftCannotSwitchPanes(){
        for(int i=0;i<=1000;i++)for(boolean left:new boolean[]{false,true}){
            float r=.004f,x=GlassPaneOptics.fitX(i/1000f,r,left);
            assertTrue(x-r>=(left?.015f:.506f)&&x+r<=(left?.494f:.985f));
        }
    }
    @Test public void rejectsInvalidSamplesWithoutWritingOutput(){
        int[] out={1,2,3,4};
        assertFalse(GlassPaneOptics.source(1600,900,.5f,.5f,.002f,.004f,0,true,out));
        assertFalse(GlassPaneOptics.source(1600,900,Float.NaN,.5f,.002f,.004f,0,true,out));
        assertFalse(GlassPaneOptics.source(0,900,.3f,.5f,.002f,.004f,0,true,out));
        assertFalse(GlassPaneOptics.source(1600,900,.3f,.5f,-.002f,.004f,0,true,out));
        assertArrayEquals(new int[]{1,2,3,4},out);
    }
}
