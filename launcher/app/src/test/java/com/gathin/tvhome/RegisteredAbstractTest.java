package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredAbstractTest {
    private static int pixel(int rgb,float x,float y,int band){
        return PhotoLightMotion.pixel(PhotoLightMotion.Kind.ABSTRACT,rgb,x,y,band,true);
    }
    @Test public void coolAndWarmBandsRemainIndependent(){
        int warm=0xffef9c28,cool=0xff207fe9;
        assertEquals(0,pixel(warm,.8f,.3f,0));
        assertTrue((pixel(warm,.8f,.3f,1)>>>24)>0);
        assertTrue((pixel(cool,.2f,.3f,0)>>>24)>0);
        assertEquals(0,pixel(cool,.2f,.3f,1));
        for(int rgb:new int[]{0xff111111,0xffffffff,0xffaaaaaa,0xff000005})
            for(int band=0;band<2;band++)assertEquals(0,pixel(rgb,.5f,.5f,band));
        assertEquals(0,pixel(cool,Float.NaN,.5f,0));
        assertEquals(0,pixel(cool,.5f,.5f,2));
    }
    @Test public void opacityBudgetAndLegacyCompatibility(){
        java.util.Random random=new java.util.Random(31);
        for(int i=0;i<10000;i++){
            int rgb=random.nextInt()|0xff000000;
            float x=random.nextFloat(),y=random.nextFloat();
            int a=pixel(rgb,x,y,0)>>>24,b=pixel(rgb,x,y,1)>>>24;
            assertTrue(a<=80&&b<=80);
            assertTrue(a==0||b==0);
            if(y>=.76f)assertTrue(a<=44&&b<=44);
            for(PhotoLightMotion.Kind k:PhotoLightMotion.Kind.values())
                assertEquals(PhotoLightMotion.pixel(k,rgb,x,y,0),PhotoLightMotion.pixel(k,rgb,x,y,0,false));
        }
    }
}
