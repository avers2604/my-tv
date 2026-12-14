package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class SkyNativeTest {
    @Test public void fallbackMatchesJavaAndRejectsBadBuffers(){
        int w=67,h=43;
        int[] mask=new int[w*h],out=new int[w*h],expected=new int[w*h];
        java.util.Random random=new java.util.Random(19);
        for(int i=0;i<mask.length;i++)mask[i]=random.nextInt();
        SkyNative.Session session=new SkyNative.Session(mask,w,h,false);
        for(int frame=0;frame<8;frame++){
            PhotoNatureMotion.fillSkyFrame(mask,expected,w,h,frame);
            assertFalse(session.fill(out,frame));
            assertArrayEquals(expected,out);
        }
        try{session.fill(mask,0);fail("alias");}catch(IllegalArgumentException valid){}
        try{session.fill(out,8);fail("frame");}catch(IllegalArgumentException valid){}
        assertArrayEquals(expected,out);
    }
}
