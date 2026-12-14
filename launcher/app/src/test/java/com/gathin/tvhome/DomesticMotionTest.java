package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class DomesticMotionTest {
    @Test public void fishTurnSmoothlyWithinFixedComposition(){
        for(int i=0;i<12;i++){
            float seed=(i+.5f)/12;
            assertEquals(DomesticMotion.fishX(0,i,seed),DomesticMotion.fishX(600,i,seed),.0001f);
            assertEquals(DomesticMotion.fishFacing(0,i,seed),DomesticMotion.fishFacing(600,i,seed),.0001f);
            boolean left=false,right=false;
            for(int t=0;t<600;t++){
                float x=DomesticMotion.fishX(t,i,seed),f=DomesticMotion.fishFacing(t,i,seed);
                assertTrue(x>=.11f&&x<=.89f&&Math.abs(f)<=1);
                left|=f<-.9f;right|=f>.9f;
                assertTrue((DomesticMotion.fishX(t+.01f,i,seed)-x)*f>=-1e-5);
            }
            assertTrue(left&&right);
        }
    }
    @Test public void runoffNeverMovesUpAndFrostIsBounded(){
        float prev=0;
        for(int i=0;i<=1000;i++){
            float v=DomesticMotion.runoff(i/1000f);
            assertTrue(v>=prev-1e-6&&v<=1);
            prev=v;
        }
        assertEquals(0,DomesticMotion.runoff(0),.0001f);
        assertEquals(1,DomesticMotion.runoff(1),.0001f);
        assertEquals(0,DomesticMotion.frost(0),0);
        assertEquals(1,DomesticMotion.frost(1),0);
        assertEquals(0,DomesticMotion.frost(Float.NaN),0);
    }
    @Test public void heatRejectsInvalidBuffersAndHandlesNonfiniteInput(){
        float[] a=new float[2*25*17],b=a.clone();
        DomesticMotion.heatMesh(a,24,16,Float.NaN,Float.NaN);
        DomesticMotion.heatMesh(b,24,16,0,0);
        assertArrayEquals(b,a,0);
        DomesticMotion.heatMesh(a,24,16,19,1);
        DomesticMotion.heatMesh(b,24,16,619,1);
        assertArrayEquals(a,b,0);
        float[] bad={7};
        try{DomesticMotion.heatMesh(bad,24,16,0,1);fail();}
        catch(IllegalArgumentException expected){}
        assertEquals(7,bad[0],0);
    }
    @Test public void heatIsLocalAndDisabledMotionIsIdentity(){
        float[] v=new float[9*7*2];
        DomesticMotion.heatMesh(v,8,6,0,0);
        for(int y=0;y<=6;y++)for(int x=0;x<=8;x++){
            int k=2*(y*9+x);
            assertEquals(x/8f,v[k],.0001f);
            assertEquals(y/6f,v[k+1],.0001f);
        }
        DomesticMotion.heatMesh(v,8,6,13,1);
        boolean moved=false;
        for(int y=0;y<=6;y++)for(int x=0;x<=8;x++){
            int k=2*(y*9+x);
            float dx=Math.abs(v[k]-x/8f);
            assertTrue(dx<=.0071f);
            assertEquals(y/6f,v[k+1],.0001f);
            if(x==0||x==8||y==0||y==6)assertEquals(0,dx,.0001f);
            else moved|=dx>.0001f;
        }
        assertTrue(moved);
    }
}
