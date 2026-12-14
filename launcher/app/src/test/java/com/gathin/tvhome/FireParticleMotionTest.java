package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class FireParticleMotionTest {
    @Test public void boundedAndPeriodicSparks(){
        float[] x={.1f,.5f,.9f},y={.2f,.4f,.6f},s={.6f,1,1.6f},a=new float[12],b=a.clone();
        for(int t=0;t<=6000;t++){
            FireParticleMotion.sparks(x,y,s,3,t*.1f,a);
            for(int i=0;i<3;i++){
                int k=i*4;
                assertTrue(a[k]>=.02f&&a[k]<=.98f);
                assertTrue(a[k+1]>=.23f-1e-6f&&a[k+1]<=.88f);
                assertTrue(a[k+2]>=0&&a[k+2]<=1);
                assertTrue(a[k+3]>=.001f&&a[k+3]<=.004f);
            }
            float pulse=FireParticleMotion.ember(t*.1f,2,.5f);
            assertTrue(pulse>=0&&pulse<=1);
        }
        FireParticleMotion.sparks(x,y,s,3,19,a);FireParticleMotion.sparks(x,y,s,3,619,b);
        assertArrayEquals(a,b,0);
    }
    @Test public void invalidBufferDoesNotChangeOutput(){
        float[] a={7,7,7};
        try{FireParticleMotion.sparks(new float[]{0},new float[]{0},new float[]{1},1,0,a);fail();}
        catch(IllegalArgumentException expected){}
        assertArrayEquals(new float[]{7,7,7},a,0);
    }
}
