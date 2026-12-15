package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class RegisteredCoastTest {
    @Test public void keepCoarseMeshCellsWithinCalibratedWater(){
        for(int cols=2;cols<=32;cols++)for(int rows=2;rows<=24;rows++){
            float[] a=new float[2*(cols+1)*(rows+1)];
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.COAST,a,cols,rows,19,1,true);
            for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
                if(x<=.57f||x>=.87f||y<=.54f||y>=.68f||x-1f/cols<.51f||x+1f/cols>.94f||y-1f/rows<.49f||y+1f/rows>.77f){
                    assertEquals(x,a[k],0);assertEquals(y,a[k+1],0);
                }
                assertTrue(Math.abs(a[k]-x)<=.0161f);
                assertTrue(Math.abs(a[k+1]-y)<=.0041f);
            }
        }
    }
    @Test public void runtimeMeshesMoveAndGlintsStayWithinWater(){
        for(int rows:new int[]{8,16}){
            int cols=rows==8?12:24;float[] a=new float[2*(cols+1)*(rows+1)],b=a.clone();
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.COAST,a,cols,rows,19,1,true);
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.COAST,b,cols,rows,20,1,true);
            assertFalse(Arrays.equals(a,b));
            PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.COAST,b,cols,rows,619,1,true);
            assertArrayEquals(a,b,0);
        }
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,.56f,.62f,.01f,.001f,true),0);
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,.72f,.62f,.01f,.001f,true)>0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,.72f,.68f,.01f,.001f,true),0);
    }
}
