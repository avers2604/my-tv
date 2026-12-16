package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class SnowAppearanceTest {
    @Test public void strengthAndEdgesFadeWithoutChangingDepth(){
        float[] a=new float[3];
        for(int i=0;i<160;i++){
            float prev=0;
            for(int s=0;s<=100;s++){
                SnowAppearance.fill(a,i,160,1,.5f,.5f,s/100f,16f/9,19);
                assertTrue(a[2]>=prev);prev=a[2];
                assertTrue(a[0]>0&&a[0]<=.005f);
                assertTrue(a[1]>0&&a[1]<=.015f);
            }
            assertEquals(i%3==0?108:i%3==1?170:220,a[2],0);
            SnowAppearance.fill(a,i,160,1,0,.5f,1,1,19);assertEquals(0,a[2],0);
            SnowAppearance.fill(a,i,160,1,.5f,1,1,1,19);assertEquals(0,a[2],0);
        }
    }
    @Test public void flutterRepeatsAndInvalidInputIsBounded(){
        float[] a=new float[3],b=new float[3];
        SnowAppearance.fill(a,2,48,1,.5f,.5f,1,1,19);
        SnowAppearance.fill(b,2,48,1,.5f,.5f,1,1,619);
        assertArrayEquals(a,b,0);
        SnowAppearance.fill(b,2,48,1,.5f,.5f,1,1,20);assertNotEquals(a[0],b[0],0);
        SnowAppearance.fill(b,0,48,Float.NaN,Float.NaN,.5f,Float.NaN,Float.NaN,Float.NaN);
        assertEquals(0,b[2],0);assertTrue(Float.isFinite(b[0])&&Float.isFinite(b[1]));
        try{SnowAppearance.fill(b,48,48,1,.5f,.5f,1,1,0);fail();}
        catch(IllegalArgumentException expected){}
    }
}
