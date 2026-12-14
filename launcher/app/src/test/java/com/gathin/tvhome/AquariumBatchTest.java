package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class AquariumBatchTest {
    @Test public void boundedFishAndBubbles(){
        float[] x={.1f,.5f,.9f},y={.2f,.4f,.6f},s={.65f,1,1.35f};
        float[] f=new float[15],b=new float[12];
        for(int i=0;i<=6000;i++){
            float phase=i*.1f;
            AquariumBatch.fish(x,y,3,phase,f);
            AquariumBatch.bubbles(x,y,s,3,phase,b);
            for(int j=0;j<3;j++){
                int k=j*5,l=j*4;
                assertTrue(f[k]>=.12f&&f[k]<=.88f);
                assertTrue(f[k+1]>=.08f&&f[k+1]<=.78f);
                assertTrue(Math.abs(f[k+2])<=1);
                assertTrue(Math.abs(f[k+3])<=.45f);
                assertTrue(f[k+4]>=0&&f[k+4]<=1);
                assertTrue(b[l]>=0&&b[l]<=1&&b[l+1]>=0&&b[l+1]<=1);
                assertTrue(b[l+2]>0&&b[l+2]<.006f);
                assertTrue(b[l+3]>=0&&b[l+3]<=1);
            }
        }
        float[] end=f.clone();
        AquariumBatch.fish(x,y,3,0,f);
        assertArrayEquals(end,f,.00001f);
        AquariumBatch.bubbles(x,y,s,3,19,b);
        float[] at=b.clone();AquariumBatch.bubbles(x,y,s,3,619,b);
        assertArrayEquals(at,b,0);
    }
    @Test public void correctPlantAspectAndRejectInvalidShape(){
        assertEquals(.5f,AquariumBatch.plantWidth(1,16f/9f)*16f/9f,.00001f);
        assertEquals(.5f,AquariumBatch.plantWidth(1,4f/3f)*4f/3f,.00001f);
        float[] out={7};
        try{AquariumBatch.fish(new float[]{0},new float[]{0},1,0,out);fail();}
        catch(IllegalArgumentException expected){}
        assertEquals(7,out[0],0);
    }
}
