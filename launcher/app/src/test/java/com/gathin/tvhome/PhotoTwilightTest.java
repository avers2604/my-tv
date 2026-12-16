package com.gathin.tvhome;

import java.time.Instant;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoTwilightTest {
    private static long seconds(String s){return Instant.parse(s).getEpochSecond();}

    @Test public void latitudeAndSeasonAffectDaylight(){
        long summer=seconds("2026-06-21T12:00:00Z");
        long winter=seconds("2026-12-21T12:00:00Z");
        assertEquals(0f,PhotoTwilight.night(summer,59.94,30.31,1),0f);
        assertTrue(PhotoTwilight.night(winter,59.94,30.31,0)>0);
        assertEquals(1f,PhotoTwilight.night(summer-43200,0,0,0),0f);
        assertEquals(0f,PhotoTwilight.night(summer,90,0,1),0f);
        assertEquals(1f,PhotoTwilight.night(summer,-90,0,0),0f);
    }

    @Test public void invalidCoordinatesOrTimePreserveFallback(){
        long t=seconds("2026-06-21T12:00:00Z");
        assertEquals(.7f,PhotoTwilight.night(t,Double.NaN,0,.7f),0f);
        assertEquals(.7f,PhotoTwilight.night(t,91,0,.7f),0f);
        assertEquals(.7f,PhotoTwilight.night(t,0,181,.7f),0f);
        assertEquals(.7f,PhotoTwilight.night(Long.MAX_VALUE,0,0,.7f),0f);
    }

    @Test public void solarTransitionIsBoundedAndContinuous(){
        long t=seconds("2026-06-21T12:00:00Z");
        for(int lat=-90;lat<=90;lat+=5)for(int lon=-180;lon<=180;lon+=15)
            for(int hour=0;hour<24;hour++){
                long at=t+hour*3600;
                float a=PhotoTwilight.night(at,lat,lon,.5f);
                float b=PhotoTwilight.night(at+60,lat,lon,.5f);
                assertTrue(Float.isFinite(a)&&a>=0&&a<=1);
                assertTrue(Math.abs(a-b)<.04f);
            }
    }

    @Test public void twilightColorIsWeatherAttenuatedAndBounded(){
        for(int i=0;i<=100;i++)for(int j=0;j<=100;j++){
            float n=i/100f,w=j/100f;
            int a=PhotoTwilight.tint(n,w,0,0,0);
            assertTrue((a>>>24)<=36);
            if(i==0||i==100||j==100)assertEquals(0,a);
            if(j<100)assertTrue((a>>>24)>=(PhotoTwilight.tint(n,(j+1)/100f,0,0,0)>>>24));
        }
        assertTrue((PhotoTwilight.tint(.18f,0,0,0,0)>>>24)>0);
        assertTrue((PhotoTwilight.tint(.6f,0,0,0,0)>>>24)>0);
        assertEquals(0,PhotoTwilight.tint(.18f,0,1,0,0));
        assertEquals(0,PhotoTwilight.tint(.18f,0,0,1,0));
        assertEquals(0,PhotoTwilight.tint(.18f,0,0,0,1));
        assertEquals(0,PhotoTwilight.tint(Float.NaN,0,0,0,0));
    }
}
