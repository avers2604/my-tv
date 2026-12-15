package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredCityTest {
    @Test public void waterMeshDoesNotReachSkylineEvenWithCoarseCells(){
        for(int cols=2;cols<=32;cols++)for(int rows=2;rows<=24;rows++){
            float[] a=new float[2*(cols+1)*(rows+1)];
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.CITY,a,cols,rows,19,1,true);
            for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
                if(y<=.85f||y-1f/rows<.75f||i==0||i==cols||j==rows)assertEquals(x,a[k],0);
                assertEquals(y,a[k+1],0);
                assertTrue(Math.abs(a[k]-x)<=.0091f);
            }
        }
    }
    @Test public void registeredCityMovesWaterButNotShoreHighlights(){
        for(int rows:new int[]{8,16}){
            int cols=rows==8?12:24;float[] a=new float[2*(cols+1)*(rows+1)],b=a.clone();
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.CITY,a,cols,rows,19,1,true);
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.CITY,b,cols,rows,20,1,true);
            assertFalse(java.util.Arrays.equals(a,b));
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.CITY,b,cols,rows,619,1,true);
            assertArrayEquals(a,b,0);
        }
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.CITY,.5f,.84f,.01f,.001f,true),0);
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.CITY,.5f,.93f,.01f,.001f,true)>0);
    }
}
