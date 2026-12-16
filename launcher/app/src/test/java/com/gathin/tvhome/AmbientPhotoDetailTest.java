package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientPhotoDetailTest {
    @Test public void fullBudgetsDecreaseWithoutRemovingBasicMotion(){
        int[] lenses={14,7,0,0,0},water={24,16,8,0,0},leaves={12,9,6,0,0};
        for(int t=0;t<5;t++){
            assertEquals(lenses[t],AmbientPhotoDetail.glassLenses(false,t));
            assertEquals(water[t],AmbientPhotoDetail.waterDetails(false,t));
            assertEquals(leaves[t],AmbientPhotoDetail.leaves(12,false,t));
            assertEquals(t<2,AmbientPhotoDetail.waterMesh(false,t));
            assertEquals(t<2,AmbientPhotoDetail.glassMerge(false,t));
            assertEquals(t<2,AmbientPhotoDetail.cloudShadows(t));
            assertEquals(t<3,AmbientPhotoDetail.nature(t));
        }
    }
    @Test public void liteBaselineIsUnchangedAndFurtherPressureIsBounded(){
        assertEquals(0,AmbientPhotoDetail.glassLenses(true,2));
        assertEquals(8,AmbientPhotoDetail.waterDetails(true,2));
        assertEquals(5,AmbientPhotoDetail.leaves(5,true,2));
        assertTrue(AmbientPhotoDetail.waterMesh(true,2));
        assertFalse(AmbientPhotoDetail.glassMerge(true,2));
        for(int t=3;t<=4;t++){
            assertFalse(AmbientPhotoDetail.waterMesh(true,t));
            assertEquals(0,AmbientPhotoDetail.waterDetails(true,t));
            assertEquals(0,AmbientPhotoDetail.leaves(5,true,t));
        }
    }
    @Test public void secondaryCountsAreMonotonicAndNeverExceedInput(){
        for(boolean weak:new boolean[]{false,true})for(int n=0;n<=100;n++){
            int previous=n;
            for(int t=0;t<=4;t++){
                int count=AmbientPhotoDetail.secondary(n,weak,t);
                assertTrue(count>=0&&count<=previous);
                if(n>0)assertTrue(count>0);
                previous=count;
            }
        }
        assertEquals(0,AmbientPhotoDetail.secondary(-1,false,4));
        assertEquals(14,AmbientPhotoDetail.glassLenses(false,-1));
        assertEquals(0,AmbientPhotoDetail.waterDetails(false,99));
        assertEquals(Integer.MAX_VALUE,AmbientPhotoDetail.secondary(Integer.MAX_VALUE,false,0));
    }
}
