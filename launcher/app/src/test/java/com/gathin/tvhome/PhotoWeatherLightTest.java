package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoWeatherLightTest {
    @Test public void clearAndInvalidWeatherIsTransparent(){
        assertEquals(0,PhotoWeatherLight.tint(0,0,0,0));
        assertEquals(0,PhotoWeatherLight.tint(Float.NaN,Float.POSITIVE_INFINITY,-1,Float.NaN));
    }
    @Test public void daytimeWeatherHasDistinctTints(){
        int cloud=PhotoWeatherLight.tint(1,0,0,0);
        int rain=PhotoWeatherLight.tint(0,1,0,0);
        int snow=PhotoWeatherLight.tint(0,0,1,0);
        assertEquals(48,cloud>>>24);
        assertEquals(48,rain>>>24);
        assertEquals(48,snow>>>24);
        assertNotEquals(cloud,rain);
        assertNotEquals(rain,snow);
        assertNotEquals(cloud,snow);
    }
    @Test public void clearNightIsContinuousAsWeatherBegins(){
        int baseline=PhotoWeatherLight.tint(0,0,0,.5f);
        for(int v:new int[]{PhotoWeatherLight.tint(.00001f,0,0,.5f),PhotoWeatherLight.tint(0,.00001f,0,.5f),PhotoWeatherLight.tint(0,0,.00001f,.5f)})
            for(int shift=0;shift<=24;shift+=8)
                assertTrue(Math.abs(((baseline>>>shift)&255)-((v>>>shift)&255))<=1);
    }
    @Test public void nightOpacityIsBoundedAndMonotone(){
        for(int c=0;c<=10;c++)for(int r=0;r<=10;r++)for(int s=0;s<=10;s++){
            int previous=-1;
            for(int n=0;n<=20;n++){
                int v=PhotoWeatherLight.tint(c/10f,r/10f,s/10f,n/20f);
                int alpha=v>>>24;
                assertTrue(alpha>=previous&&alpha<=154);
                if(n==20)assertEquals(0x132337,v&0xffffff);
                previous=alpha;
            }
        }
    }
}
