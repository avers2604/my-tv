package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class FirePhotoMotionTest {
    @Test public void lowerLogBedAndAdjacentCellsRemainFixed(){
        for(int cols=2;cols<=32;cols++)for(int rows=2;rows<=24;rows++){
            float[] a=new float[2*(cols+1)*(rows+1)];
            FirePhotoMotion.mesh(a,cols,rows,19,1);
            for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
                if(i==0||i==cols||j==0||j==rows||y>=.34f||y+1f/rows>.39f){
                    assertEquals(x,a[k],0);assertEquals(y,a[k+1],0);
                }
                assertTrue(Math.abs(a[k]-x)<=.0121f);
                assertTrue(Math.abs(a[k+1]-y)<=.0031f);
            }
        }
    }
    @Test public void fullAndLiteMoveAndRepeat(){
        for(int rows:new int[]{8,16}){
            int cols=rows==8?12:24;
            float[] a=new float[2*(cols+1)*(rows+1)],b=a.clone();
            FirePhotoMotion.mesh(a,cols,rows,19,1);
            FirePhotoMotion.mesh(b,cols,rows,20,1);
            assertFalse(java.util.Arrays.equals(a,b));
            FirePhotoMotion.mesh(b,cols,rows,619,1);
            assertArrayEquals(a,b,0);
            FirePhotoMotion.mesh(a,cols,rows,0,0);
            FirePhotoMotion.mesh(b,cols,rows,Float.NaN,Float.NaN);
            assertArrayEquals(a,b,0);
        }
    }
}
