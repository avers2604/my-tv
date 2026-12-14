package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class GlassDropBatchTest {
    @Test public void stableBeadsAndBoundedDrops(){
        float[] x={.1f,.5f,.9f},y={.2f,.4f,.6f},s={.6f,1,1.6f},a=new float[24],b=a.clone();
        for(int t=0;t<=6000;t++){
            GlassDropBatch.fill(x,y,s,3,t*.1f,1,16f/9f,a);
            assertEquals(.035f+.93f*x[0],a[0],0);
            assertEquals(.03f+.94f*y[0],a[1],0);
            for(int i=0;i<3;i++){
                int k=8*i;
                assertTrue(a[k]>=.035f&&a[k]<=.965f);
                assertTrue(a[k+1]>=.03f&&a[k+1]<=.97f);
                assertTrue(a[k+2]>0&&a[k+2]<=.006f);
                assertTrue(a[k+3]>0&&a[k+3]<=.04f);
                assertTrue(a[k+4]>=0&&a[k+4]<=1);
                assertTrue(a[k+5]>=.025f&&a[k+5]<=a[k+1]);
                assertTrue(Math.abs(a[k+6])<=.0041f);
                assertTrue(a[k+7]>=0&&a[k+7]<=.025f);
            }
        }
        GlassDropBatch.fill(x,y,s,3,19,1,16f/9f,a);
        GlassDropBatch.fill(x,y,s,3,619,1,16f/9f,b);
        assertArrayEquals(a,b,0);
        GlassDropBatch.fill(x,y,s,3,19,0,16f/9f,b);
        for(int i=0;i<3;i++)assertEquals(0,b[8*i+4],0);
    }
    @Test public void invalidBufferRejectedBeforeMutation(){
        float[] bad={7};
        try{GlassDropBatch.fill(new float[]{0},new float[]{0},new float[]{1},1,0,1,1,bad);fail();}
        catch(IllegalArgumentException expected){}
        assertEquals(7,bad[0],0);
    }
}
