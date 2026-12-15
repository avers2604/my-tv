package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class RegisteredLakeTest {
    @Test public void calibratedWaterIsConservativeAndMoves(){
        for(int[] size:new int[][]{{12,8},{24,16}}){
            int cols=size[0],rows=size[1];float[] a=new float[2*(cols+1)*(rows+1)],b=a.clone();
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.LAKE,a,cols,rows,0,1,true);
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.LAKE,b,cols,rows,1,1,true);
            boolean moved=false;
            for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
                if(x<=.50f||x>=.94f||y<=.61f||y>=.80f){assertEquals(x,a[k],0);assertEquals(x,b[k],0);}
                assertEquals(y,a[k+1],0);assertEquals(y,b[k+1],0);
                assertTrue(Math.abs(x-a[k])<=.0121f);moved|=a[k]!=b[k];
            }
            assertTrue(moved);
        }
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.LAKE,.50f,.70f,.01f,.001f,true),0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.LAKE,.68f,.80f,.01f,.001f,true),0);
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.LAKE,.70f,.70f,.01f,.001f,true)>0);
    }
    @Test public void originalProfilesAreUnchangedByDefault(){
        for(PhotoWaterMotion.Profile p:PhotoWaterMotion.Profile.values()){
            float[] a=new float[2*25*17],b=a.clone();
            PhotoWaterMotion.mesh(p,a,24,16,19,1);
            PhotoWaterMotion.mesh(p,b,24,16,19,1,false);
            assertArrayEquals(a,b,0);
        }
    }
}
