package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredAquariumMotionTest {
    @Test public void fishRemainInCentralSwimmingAreaAndRetainMotion(){
        float[] f={.13f,.085f,-1,.3f,.6f,.87f,.755f,1,-.2f,.4f};
        RegisteredAquariumMotion.fish(f);
        assertEquals(.32f,f[0],.000001f);
        assertEquals(.18f,f[1],.000001f);
        assertEquals(.68f,f[5],.000001f);
        assertEquals(.50f,f[6],.000001f);
        assertEquals(-1,f[2],0);
        assertEquals(.3f,f[3],0);
        assertEquals(.6f,f[4],0);
    }
    @Test public void bubbleStreamsAndPlantRootsAreBounded(){
        float[] b={0,0,.002f,.7f,1,1,.003f,.8f,0,1,.004f,.2f};
        RegisteredAquariumMotion.bubbles(b);
        assertEquals(.33f,b[0],.000001f);
        assertEquals(.67f,b[4],.000001f);
        assertEquals(.08f,b[1],.000001f);
        assertEquals(.78f,b[5],.000001f);
        assertEquals(.002f,b[2],0);
        assertEquals(.7f,b[3],0);
        for(int i=0;i<6;i++)for(boolean front:new boolean[]{false,true}){
            float x=RegisteredAquariumMotion.plantX(i,front);
            assertTrue(x>=.05f&&x<=.95f);
            assertEquals(x,RegisteredAquariumMotion.plantX(i,front),0);
        }
    }
}
