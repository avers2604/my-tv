package com.gathin.tvhome;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoOverlayCompositeTest {
    @Test public void transparentAndOpaqueEndpoints(){
        assertEquals(0,PhotoOverlayComposite.over(0x00123456,0x00654321));
        assertEquals(0x80123456,PhotoOverlayComposite.over(0x80123456,0));
        assertEquals(0x80123456,PhotoOverlayComposite.over(0,0x80123456));
        assertEquals(0xffabcdef,PhotoOverlayComposite.over(0x80123456,0xffabcdef));
    }

    @Test public void sourceOverMatchesTwoPassReference(){
        Random random=new Random(20);
        for(int i=0;i<20000;i++){
            int bottom=random.nextInt(),top=random.nextInt(),bg=random.nextInt();
            int merged=PhotoOverlayComposite.over(bottom,top);
            double a=(bottom>>>24)/255.0,b=(top>>>24)/255.0,m=(merged>>>24)/255.0;
            assertEquals(b+a*(1-b),m,.5/255+1e-10);
            for(int shift=0;shift<24;shift+=8){
                int base=(bg>>>shift)&255,x=(bottom>>>shift)&255,y=(top>>>shift)&255,z=(merged>>>shift)&255;
                double expected=(base*(1-a)+x*a)*(1-b)+y*b;
                double actual=base*(1-m)+z*m;
                assertEquals(expected,actual,1.01);
            }
        }
    }
}
