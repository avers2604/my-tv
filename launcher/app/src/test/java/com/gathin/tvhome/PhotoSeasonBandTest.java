package com.gathin.tvhome;

import java.util.Arrays;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoSeasonBandTest {
    private static final String LF="f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a";
    private static final String LL="bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24";
    private static final String CF="3fdc7182a3f7694a226d2564fb958d2813c2a8128647420e31609ba1b311b3a4";
    private static final String CL="0cbdc22a35990a943d851987b5a34f21a6c7c5c8cce4dcba567e8b8cf57ca834";

    @Test public void matchesOriginalAcrossRegisteredAndLegacyScenes(){
        Random rng=new Random(21);
        for(int[] size:new int[][]{{1,1},{4,7},{50,100},{137,113},{960,540},{1600,900}}){
            int w=size[0],h=size[1],cap=w*Math.min(8,h);
            int[] p=new int[cap],q=new int[cap],m=new int[cap],l=new int[cap];
            for(String scene:new String[]{"lake","city","coast","window"})
                for(int season=1;season<=4;season++){
                    String exact="lake".equals(scene)?(w==960?LL:LF):"city".equals(scene)?(w==960?CL:CF):null;
                    for(String digest:new String[]{null,exact,"wrong"}){
                        PhotoSeasonBand band=new PhotoSeasonBand(scene,season,w,h,digest);
                        for(int y=0;y<h;y+=8){
                            int rows=Math.min(8,h-y);
                            for(int k=0;k<cap;k++){
                                p[k]=rng.nextInt();m[k]=k%3==0?0xffff0000:rng.nextInt();
                                l[k]=k%5==0?0:k%3==0?0xffffffff:rng.nextInt();
                            }
                            System.arraycopy(p,0,q,0,cap);
                            PhotoSeasonLayer.blendBand(scene,season,p,m,l,w,h,y,rows,digest);
                            band.blend(q,m,l,y,rows);
                            assertArrayEquals(p,q);
                        }
                    }
                }
        }
    }

    @Test public void invalidBandLeavesBuffersUntouched(){
        PhotoSeasonBand band=new PhotoSeasonBand("window",4,10,9,null);
        int[] p=new int[80],m=new int[80],l=new int[80];
        Arrays.fill(p,0xff123456);int[] before=p.clone();
        try{band.blend(p,m,l,8,2);fail("invalid rows");}catch(IllegalArgumentException expected){}
        assertArrayEquals(before,p);
        try{band.blend(p,p,l,0,8);fail("alias");}catch(IllegalArgumentException expected){}
        assertArrayEquals(before,p);
    }
}
