package com.gathin.tvhome;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredCitySeasonTest {
    private static final String FULL="3fdc7182a3f7694a226d2564fb958d2813c2a8128647420e31609ba1b311b3a4";
    private static final String LITE="0cbdc22a35990a943d851987b5a34f21a6c7c5c8cce4dcba567e8b8cf57ca834";
    @Test public void onlyExactMasterAndSizeMatch(){
        assertTrue(RegisteredCitySeason.matches("city",FULL,1600,900));
        assertTrue(RegisteredCitySeason.matches("city",LITE,960,540));
        assertFalse(RegisteredCitySeason.matches("city",FULL,960,540));
        assertFalse(RegisteredCitySeason.matches("lake",FULL,1600,900));
        assertFalse(RegisteredCitySeason.matches("city",null,1600,900));
    }
    @Test public void fullPermissionCannotModifyOutsideRegisteredGroves(){
        for(int[] size:new int[][]{{1600,900},{960,540}}){
            int w=size[0],h=size[1];String digest=w==1600?FULL:LITE;
            int[] p=new int[w*8],m=new int[w*8],l=new int[w*8];
            Arrays.fill(m,0xffff0000);Arrays.fill(l,0xffffffff);
            for(int y=0;y<h;y+=8){
                int rows=Math.min(8,h-y);Arrays.fill(p,0xff000000);
                PhotoSeasonLayer.blendBand("city",3,p,m,l,w,h,y,rows,digest);
                for(int j=0;j<rows;j++)for(int x=0;x<w;x++){
                    float xx=(x+.5f)/w,yy=(y+j+.5f)/h;
                    boolean allowed=(xx>.82f&&xx<.985f&&yy>.667f&&yy<.735f)
                        ||(xx>.12f&&xx<.24f&&yy>.715f&&yy<.735f);
                    assertEquals(allowed?0xffffffff:0xff000000,p[j*w+x]);
                }
            }
        }
    }
    @Test public void unregisteredCityKeepsLegacyWaterGuard(){
        int w=1600,h=900;int[] p=new int[w*8],m=new int[w*8],l=new int[w*8];
        Arrays.fill(p,0xff000000);Arrays.fill(m,0xffff0000);Arrays.fill(l,0xffffffff);
        PhotoSeasonLayer.blendBand("city",4,p,m,l,w,h,630,8,"unknown");
        for(int v:p)assertEquals(0xff000000,v);
    }
}
