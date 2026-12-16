package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class GlassFrostTest {
    @Test public void crystalsGrowFromFixedRootsWithinTheirPane(){
        float[] out=new float[GlassFrost.SEGMENTS*4];
        for(int i=0;i<32;i++)for(boolean weak:new boolean[]{false,true}){
            float prev=0,rootX=0,rootY=0;
            boolean rooted=false;
            for(int t=0;t<=100;t++){
                int count=GlassFrost.fill(out,i,.7f,.4f,t/100f,16f/9f,weak);
                assertTrue(count>=0&&count<=(weak?7:13));
                if(t==0)assertEquals(0,count);
                if(count==0)continue;
                float l=i%6<3?GlassPaneOptics.LEFT:GlassPaneOptics.MULLION_RIGHT;
                float r=i%6<3?GlassPaneOptics.MULLION_LEFT:GlassPaneOptics.RIGHT;
                for(int k=0;k<count*4;k+=2){
                    assertTrue(out[k]>=l&&out[k]<=r);
                    assertTrue(out[k+1]>=GlassPaneOptics.TOP&&out[k+1]<=GlassPaneOptics.BOTTOM);
                }
                float len=(float)Math.hypot(out[2]-out[0],out[3]-out[1]);
                assertTrue(len>=prev-.000001f);
                if(rooted){assertEquals(rootX,out[0],0);assertEquals(rootY,out[1],0);}
                rootX=out[0];rootY=out[1];rooted=true;prev=len;
                if(t==100)assertEquals(weak?7:13,count);
            }
        }
    }
    @Test public void deterministicGeometryAndInvalidInput(){
        float[] a=new float[GlassFrost.SEGMENTS*4],b=a.clone();
        assertEquals(GlassFrost.fill(a,5,.9f,.3f,.8f,1,false),GlassFrost.fill(b,5,.9f,.3f,.8f,1,false));
        assertArrayEquals(a,b,0);
        assertEquals(0,GlassFrost.fill(a,0,.4f,.5f,Float.NaN,1,false));
        try{GlassFrost.fill(new float[1],0,0,0,1,1,false);fail();}
        catch(IllegalArgumentException expected){}
    }
}
