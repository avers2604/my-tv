package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class GlassRunoffTest {
    private static float[] pair(float dx){
        return new float[]{.25f,.40f,.002f,.004f,.8f,.39f,0,.001f,
                           .25f+dx,.40f,.003f,.006f,.9f,.35f,0,.003f};
    }
    @Test public void overlappingBeadFadesAndRunnerGrows(){
        float[] f=pair(0);
        GlassRunoff.prepare(f,new float[]{.25f,.25f},true,new boolean[2]);
        assertTrue(f[4]<.8f);assertTrue(f[10]>.003f);
        assertTrue(f[10]<=.0042f);
        assertEquals(.9f,f[12],0);
    }
    @Test public void farApartDifferentPanesAndLiteDoNotMerge(){
        for(int mode=0;mode<3;mode++){
            float[] f=pair(mode==0?.1f:0);
            GlassRunoff.prepare(f,new float[]{.25f,mode==1?.75f:.25f},mode!=2,new boolean[2]);
            assertEquals(.8f,f[4],0);assertEquals(.003f,f[10],0);
        }
    }
    @Test public void eachBeadCanBeClaimedOnce(){
        float[] f=java.util.Arrays.copyOf(pair(0),24);
        System.arraycopy(f,8,f,16,8);
        boolean[] claimed=new boolean[3];
        GlassRunoff.prepare(f,new float[]{.25f,.25f,.25f},true,claimed);
        assertTrue(claimed[0]);assertTrue(f[10]>.003f);
        assertEquals(.003f,f[18],0);
    }
}
