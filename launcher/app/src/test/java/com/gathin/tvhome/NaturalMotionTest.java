package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class NaturalMotionTest {
    @Test public void plantRootsRemainFixedAndLoopIsContinuous(){
        float[] mesh=new float[2*5*9];
        for(int t=0;t<=6000;t++){
            NaturalMotion.plantMesh(mesh,4,8,t*.1f,3,.7f,1);
            for(int y=0;y<=8;y++)for(int x=0;x<=4;x++){
                int k=2*(y*5+x);float u=x/4f-.5f,v=y/8f-1;
                assertTrue(Math.abs(mesh[k]-u)<=.181f);
                assertEquals(v,mesh[k+1],0);
                if(y==8)assertEquals(u,mesh[k],0);
            }
        }
        float[] end=mesh.clone();
        NaturalMotion.plantMesh(mesh,4,8,0,3,.7f,1);
        assertArrayEquals(end,mesh,.00001f);
        NaturalMotion.plantMesh(mesh,4,8,22,3,.7f,0);
        for(int y=0;y<=8;y++)for(int x=0;x<=4;x++)
            assertEquals(x/4f-.5f,mesh[2*(y*5+x)],0);
    }
    @Test public void flameWidthAndOpacityStayBounded(){
        for(int t=0;t<=6000;t++){
            float phase=t*.1f,w=NaturalMotion.flameWidth(phase,3,.7f);
            int alpha=NaturalMotion.flameOpacity(phase,3,.7f);
            assertTrue(w>=.7f&&w<=1.3f);
            assertTrue(alpha>=140&&alpha<=240);
        }
    }
    @Test public void runoffMonotonicAndSnowHasDepth(){
        for(int i=0;i<3;i++){
            float prev=0;
            for(int j=0;j<=1000;j++){
                float next=NaturalMotion.runoff(j/1000f,i);
                assertTrue(next>=prev-1e-6&&next<=1);prev=next;
            }
            assertEquals(1,prev,.000001f);
        }
        assertTrue(NaturalMotion.snowRadius(0)<NaturalMotion.snowRadius(2));
        assertTrue(NaturalMotion.snowSpeed(0)<NaturalMotion.snowSpeed(2));
        assertEquals(0,NaturalMotion.snowAlpha(0,0));
        assertTrue(NaturalMotion.snowAlpha(2,1)>NaturalMotion.snowAlpha(0,1));
    }
}
