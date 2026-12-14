package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class SeasonNativeTest {
    @Test public void javaFallbackMatchesPixelKernelAndKeepsUnusedTail(){
        SeasonNative.Session session=new SeasonNative.Session("window",4,67,43,false);
        int[] pixels=new int[67*8],mask=new int[pixels.length];
        java.util.Arrays.fill(pixels,0xff336633);
        java.util.Arrays.fill(mask,0xffffff00);
        int[] expected=pixels.clone();
        for(int y=40;y<43;y++)for(int x=0;x<67;x++){
            int k=(y-40)*67+x;
            expected[k]=PhotoSeasonPixels.apply("window",4,expected[k],mask[k],(x+.5f)/67,(y+.5f)/43);
        }
        assertFalse(session.grade(pixels,mask,40,3));
        assertArrayEquals(expected,pixels);
        try{session.grade(pixels,mask,40,4);fail("bad band");}
        catch(IllegalArgumentException expectedError){}
        assertArrayEquals(expected,pixels);
    }
}
