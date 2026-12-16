package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AquariumDepthTest {
    @Test public void stableFarToNearOrder(){
        float[] depth={.8f,.2f,.8f,Float.NaN,.2f};
        int[] order=new int[depth.length];
        AquariumDepth.order(depth,depth.length,order);
        assertArrayEquals(new int[]{3,1,4,0,2},order);
        try{AquariumDepth.order(depth,depth.length,new int[1]);fail();}
        catch(IllegalArgumentException expected){}
    }
    @Test public void turningKeepsVisibleSilhouette(){
        for(int i=-1000;i<=1000;i++){
            float v=i/1000f,w=AquariumDepth.turnWidth(v);
            assertTrue(Math.abs(w)>=.12f&&Math.abs(w)<=1);
            assertTrue(v<0?w<0:w>0);
            assertTrue(AquariumDepth.turnAlpha(v)>=170&&AquariumDepth.turnAlpha(v)<=255);
        }
        assertEquals(170,AquariumDepth.turnAlpha(0));
        assertEquals(255,AquariumDepth.turnAlpha(1));
        assertEquals(.82f,AquariumDepth.scale(0),.000001f);
        assertEquals(1.08f,AquariumDepth.scale(1),.000001f);
    }
}
