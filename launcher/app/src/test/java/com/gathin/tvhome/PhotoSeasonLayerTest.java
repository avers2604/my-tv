package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoSeasonLayerTest {
    @Test public void layerCannotChangeProtectedOrUnapprovedPixels(){
        int base=0xff203040,patch=0xffffffff;
        assertEquals(base,PhotoSeasonLayer.apply("lake",4,base,0xffffffff,patch,.7f,.7f));
        assertEquals(base,PhotoSeasonLayer.apply("window",4,base,0xffffffff,patch,.01f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("window",4,base,0xff0000ff,patch,.5f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("window",3,base,0xff00ff00,patch,.5f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("window",4,base,0x00ffffff,patch,.5f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("window",4,base,0xffff0000,0x00ffffff,.5f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("space",4,base,0xffffffff,patch,.5f,.5f));
        assertEquals(base,PhotoSeasonLayer.apply("window",0,base,0xffffffff,patch,.5f,.5f));
    }
    @Test public void opacityNeverExceedsPermittedMaskAndPreservesMasterAlpha(){
        int base=0x9a000000,patch=0xffffffff;
        assertEquals(0x9a808080,PhotoSeasonLayer.apply("window",4,base,0xff800000,patch,.5f,.5f));
        assertEquals(0x9a404040,PhotoSeasonLayer.apply("window",4,base,0x4080ff00,patch,.5f,.5f));
        assertEquals(0x9a202020,PhotoSeasonLayer.apply("window",1,base,0xffff0000,0x20ffffff,.5f,.5f));
        assertEquals(0x9affffff,PhotoSeasonLayer.apply("window",4,base,0xff00ff00,patch,.5f,.5f));
    }
    @Test public void bandValidationAndUnusedTail(){
        int[] pixels=new int[32],mask=new int[32],layer=new int[32];
        java.util.Arrays.fill(pixels,0xff000000);
        java.util.Arrays.fill(mask,0xffff0000);
        java.util.Arrays.fill(layer,0xffffffff);
        PhotoSeasonLayer.blendBand("window",3,pixels,mask,layer,4,10,8,2);
        for(int i=0;i<8;i++)assertEquals(0xffffffff,pixels[i]);
        for(int i=8;i<32;i++)assertEquals(0xff000000,pixels[i]);
        try{PhotoSeasonLayer.blendBand("window",3,pixels,mask,pixels,4,10,8,2);fail();}catch(IllegalArgumentException expected){}
        try{PhotoSeasonLayer.blendBand("window",3,pixels,mask,layer,4,10,9,2);fail();}catch(IllegalArgumentException expected){}
    }
}
