package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoWaterMotionTest {
    @Test public void allProfilesAndResolutionsKeepProtectedVerticesFixed() {
        for(PhotoWaterMotion.Profile p:PhotoWaterMotion.Profile.values())
            for(int[] size:new int[][]{{12,8},{24,16}}){
                int cols=size[0],rows=size[1];
                float[] a=new float[2*(cols+1)*(rows+1)],b=a.clone();
                PhotoWaterMotion.mesh(p,a,cols,rows,0,1);
                PhotoWaterMotion.mesh(p,b,cols,rows,1,1);
                boolean moved=false;
                for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                    int k=2*(j*(cols+1)+i);float x=i/(float)cols,y=j/(float)rows;
                    boolean fixed=p==PhotoWaterMotion.Profile.LAKE?x<=.32f||x>=1||y<=.60f||y>=1:
                        p==PhotoWaterMotion.Profile.CITY?x<=0||x>=1||y<=.66f||y>=1:
                        x<=.48f||x>=.80f||y<=.54f||y>=.68f;
                    if(fixed){
                        assertEquals(x,a[k],0);assertEquals(y,a[k+1],0);
                        assertEquals(x,b[k],0);assertEquals(y,b[k+1],0);
                    }
                    if(a[k]!=b[k]||a[k+1]!=b[k+1])moved=true;
                    assertTrue(Math.abs(a[k]-x)<=.0161f);
                    assertTrue(Math.abs(a[k+1]-y)<=.0041f);
                }
                assertTrue(p.toString(),moved);
                PhotoWaterMotion.mesh(p,b,cols,rows,600,1);
                assertArrayEquals(a,b,0);
                PhotoWaterMotion.mesh(p,b,cols,rows,Float.NaN,0);
                for(int j=0;j<=rows;j++)for(int i=0;i<=cols;i++){
                    int k=2*(j*(cols+1)+i);
                    assertEquals(i/(float)cols,b[k],0);
                    assertEquals(j/(float)rows,b[k+1],0);
                }
            }
    }
    @Test public void fineRipplesStayWithinExistingDisplacementBudget(){
        for(PhotoWaterMotion.Profile p:PhotoWaterMotion.Profile.values()){
            float[] a=new float[2*25*17],b=a.clone();
            PhotoWaterMotion.mesh(p,a,24,16,19,1);
            PhotoWaterMotion.mesh(p,b,24,16,619,1);
            assertArrayEquals(a,b,0);
            for(int j=0;j<=16;j++)for(int i=0;i<=24;i++){
                int k=2*(j*25+i);
                assertTrue(Math.abs(a[k]-i/24f)<=.0161f);
                assertTrue(Math.abs(a[k+1]-j/16f)<=.0041f);
            }
        }
        assertEquals(0f,PhotoWaterMotion.reflectionWeight(0,1,1),0);
        assertTrue(PhotoWaterMotion.reflectionWeight(.7f,.2f,.2f)>PhotoWaterMotion.reflectionWeight(.7f,.9f,.2f));
        assertTrue(PhotoWaterMotion.reflectionWeight(.7f,.2f,.2f)>PhotoWaterMotion.reflectionWeight(.7f,.2f,.9f));
    }
    @Test public void glintsNeverCrossProtectedWaterEdges(){
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.LAKE,.65f,.82f,.01f,.001f)>0);
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.CITY,.5f,.85f,.01f,.001f)>0);
        assertTrue(PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,.64f,.62f,.01f,.001f)>0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.LAKE,.33f,.82f,.02f,.001f),0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.CITY,.5f,.67f,.01f,.02f),0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,.79f,.62f,.02f,.001f),0);
        assertEquals(0f,PhotoWaterMotion.glintWeight(PhotoWaterMotion.Profile.COAST,Float.NaN,.62f,.02f,.001f),0);
    }
    @Test(expected=IllegalArgumentException.class)
    public void missingProfileRejected(){
        PhotoWaterMotion.mesh(null,new float[18],2,2,0,1);
    }
}
