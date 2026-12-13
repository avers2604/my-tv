package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoLakeMotionTest {
    @Test public void fixedTerrainAndBoundedWaterMotion() {
        int cols=24,rows=16;float[] v=new float[(cols+1)*(rows+1)*2];
        PhotoLakeMotion.mesh(v,cols,rows,0,1);
        boolean moved=false;
        for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
            int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
            assertEquals(y,v[k+1],0f);
            if(x<=.32f||x>=1||y<=.60f||y>=1)assertEquals(x,v[k],0f);
            else if(v[k]!=x)moved=true;
            assertTrue(Math.abs(v[k]-x)<=.0121f);
        }
        assertTrue(moved);
    }
    @Test public void phaseChangesAndNeutralFallback() {
        int cols=12,rows=8;float[] a=new float[(cols+1)*(rows+1)*2],b=a.clone();
        PhotoLakeMotion.mesh(a,cols,rows,0,1);
        PhotoLakeMotion.mesh(b,cols,rows,1,1);
        assertFalse(java.util.Arrays.equals(a,b));
        PhotoLakeMotion.mesh(a,cols,rows,600,1);
        PhotoLakeMotion.mesh(b,cols,rows,0,1);
        assertArrayEquals(a,b,0f);
        PhotoLakeMotion.mesh(a,cols,rows,Float.NaN,0);
        for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++)
            assertEquals(i/(float)cols,a[2*(j*(cols+1)+i)],0f);
    }
    @Test(expected=IllegalArgumentException.class)
    public void oversizedMeshRejected(){PhotoLakeMotion.mesh(new float[2],100,100,0,1);}
}
