package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class RegisteredAuroraTest {
    @Test public void protectsLandAndAllowsColoredSkyAndReflection(){
        int green=0xff12cf65,purple=0xff9638c4;
        for(int band=0;band<2;band++){
            assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,green,.1f,.2f,band,true));
            assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,green,.6f,.63f,band,true));
            assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,green,.6f,.94f,band,true));
            assertTrue((PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,green,.5f,.4f,band,true)>>>24)>0);
            assertTrue((PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,purple,.5f,.2f,band,true)>>>24)>0);
            assertTrue((PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,green,.6f,.77f,band,true)>>>24)>0);
            assertEquals(0,PhotoLightMotion.pixel(PhotoLightMotion.Kind.AURORA,0xffdddddd,.5f,.2f,band,true));
        }
    }
    @Test public void legacyLightingIsUnchanged(){
        for(PhotoLightMotion.Kind k:PhotoLightMotion.Kind.values())
            assertEquals(PhotoLightMotion.pixel(k,0xff30c090,.5f,.2f,0),
                PhotoLightMotion.pixel(k,0xff30c090,.5f,.2f,0,false));
    }
}
