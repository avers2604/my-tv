package com.gathin.tvhome;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredLakeReflectionTest {
    private static final String FULL="f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a";
    private static final String LITE="bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24";

    @Test public void onlyExactLakeMastersAndAutumnWinterExtendProtection(){
        for(int[] dim:new int[][]{{1600,900},{960,540}}){
            int w=dim[0],h=dim[1];String digest=w==1600?FULL:LITE;
            int[] p=new int[w*8],m=new int[w*8],l=new int[w*8];
            Arrays.fill(m,0xffff0000);Arrays.fill(l,0xffffffff);
            for(int season=1;season<=4;season++)for(String d:new String[]{digest,"unknown",w==1600?LITE:FULL})
                for(int y=0;y<h;y+=8){
                    int rows=Math.min(8,h-y);Arrays.fill(p,0xff000000);
                    PhotoSeasonLayer.blendBand("lake",season,p,m,l,w,h,y,rows,d);
                    for(int j=0;j<rows;j++)for(int x=0;x<w;x++){
                        float xx=(x+.5f)/w,yy=(y+j+.5f)/h;
                        boolean old=!(xx<=.015f||xx>=.985f||yy<=.015f||yy>=.985f||(xx>=.27f&&yy>=.53f));
                        boolean extension=season>=3&&digest.equals(d)&&xx>.35f&&xx<.985f&&yy>.53f&&yy<.66f;
                        assertEquals(old?0xffffffff:extension?0xffa0a0a0:0xff000000,p[j*w+x]);
                    }
                }
        }
    }

    @Test public void reflectionStillRequiresMaskAndLayerAlpha(){
        int w=1600,h=900,y=540,x=800;int[] p=new int[w*8],m=new int[w*8],l=new int[w*8];
        Arrays.fill(p,0xff000000);Arrays.fill(l,0xffffffff);
        PhotoSeasonLayer.blendBand("lake",4,p,m,l,w,h,y,1,FULL);
        assertEquals(0xff000000,p[x]);
        Arrays.fill(m,0xffff0000);Arrays.fill(l,0x20ffffff);
        PhotoSeasonLayer.blendBand("lake",4,p,m,l,w,h,y,1,FULL);
        assertEquals(0xff202020,p[x]);
        assertEquals(0xff000000,PhotoSeasonLayer.apply("lake",4,0xff000000,0xffff0000,0xffffffff,.5f,.6f));
    }
}
