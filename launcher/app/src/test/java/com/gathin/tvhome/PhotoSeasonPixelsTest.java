package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoSeasonPixelsTest {
    private static final int BASE=0xff527b38,VEG=0xffff0000,SNOW=0xff00ff00;
    @Test public void unmaskedAndNeutralPixelsRemainExact(){
        for(String scene:new String[]{"lake","city","coast","window"}){
            for(int season=0;season<5;season++){
                assertEquals(BASE,PhotoSeasonPixels.apply(scene,season,BASE,0xff000000,.4f,.4f));
                assertEquals(BASE,PhotoSeasonPixels.apply(scene,season,BASE,VEG,0,.4f));
            }
            assertEquals(BASE,PhotoSeasonPixels.apply(scene,0,BASE,VEG,.4f,.4f));
        }
        assertEquals(BASE,PhotoSeasonPixels.apply("window",3,BASE,0x00ff0000,.4f,.4f));
    }
    @Test public void vegetationAndSnowChangeOnlyWithinApprovedRegions(){
        for(int season=1;season<=4;season++)
            assertNotEquals(BASE,PhotoSeasonPixels.apply("lake",season,BASE,VEG,.4f,.4f));
        assertEquals(BASE,PhotoSeasonPixels.apply("lake",3,BASE,VEG,.6f,.85f));
        assertEquals(BASE,PhotoSeasonPixels.apply("city",4,BASE,SNOW,.5f,.9f));
        assertEquals(BASE,PhotoSeasonPixels.apply("coast",4,BASE,SNOW,.6f,.6f));
        assertNotEquals(BASE,PhotoSeasonPixels.apply("window",4,BASE,SNOW,.4f,.6f));
        assertEquals(BASE,PhotoSeasonPixels.apply("window",2,BASE,SNOW,.4f,.6f));
        assertEquals(BASE,PhotoSeasonPixels.apply("space",4,BASE,VEG,.4f,.4f));
    }
}
