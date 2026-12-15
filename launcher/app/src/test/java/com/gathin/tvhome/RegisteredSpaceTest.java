package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredSpaceTest {
    private static int p(int rgb,float x,float y,int band){
        return PhotoLightMotion.pixel(PhotoLightMotion.Kind.SPACE,rgb,x,y,band,true);
    }
    @Test public void celestialObjectsAndSunriseStayFixed(){
        int warm=0xffe6a650,blue=0xff246ddd;
        assertEquals(0,p(warm,.12f,.18f,0));
        assertEquals(0,p(blue,.88f,.16f,1));
        assertEquals(0,p(warm,.65f,.49f,0));
        assertEquals(0,p(blue,.65f,.48f,1));
        for(int y=0;y<180;y++)for(int x=0;x<320;x++)for(int band=0;band<2;band++){
            float u=(x+.5f)/320,v=(y+.5f)/180;
            for(int rgb:new int[]{warm,blue,0xffffffff,0xff444444,0xff101010,0xff40c060}){
                int pixel=p(rgb,u,v,band);
                assertTrue((pixel>>>24)<=60);
                if(v<.35f||rgb==0xffffffff||rgb==0xff444444||rgb==0xff101010||rgb==0xff40c060)
                    assertEquals(0,pixel);
                if(u>.57f&&u<.74f&&v<.62f)assertEquals(0,pixel);
            }
        }
    }
    @Test public void cityAndAtmosphericBandsAreIndependent(){
        int warm=0xffe6a650,blue=0xff246ddd;
        assertTrue((p(warm,.45f,.72f,0)>>>24)>0);
        assertEquals(0,p(warm,.45f,.72f,1));
        assertTrue((p(blue,.30f,.40f,1)>>>24)>0);
        assertEquals(0,p(blue,.30f,.40f,0));
        assertEquals(0,p(blue,Float.NaN,.40f,1));
        assertEquals(0,p(blue,.30f,.40f,2));
    }
}
