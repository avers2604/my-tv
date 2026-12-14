package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeatherParticleMotionTest {
    @Test public void layersMoveAtDifferentRatesAndStayInBounds(){
        float[] seed={.1f,.2f,.3f},speed={1,1,1};
        float[] rx=seed.clone(),ry={0,0,0},sx=seed.clone(),sy={0,0,0};
        WeatherParticleMotion.advance(seed,speed,rx,ry,sx,sy,.1f,0,0,false,true);
        assertTrue(sy[0]<sy[1]&&sy[1]<sy[2]);
        assertArrayEquals(seed,rx,0);assertArrayEquals(new float[3],ry,0);
        for(int i=0;i<6000;i++){
            WeatherParticleMotion.advance(seed,speed,rx,ry,sx,sy,.1f,i*.1f,i%2==0?1:-1,true,true);
            for(float[] a:new float[][]{rx,ry,sx,sy})for(float v:a)assertTrue(v>=0&&v<1);
        }
    }
    @Test public void subpixelNegativeWrapCannotRoundToOne(){
        float[] seed={0},speed={1},rx={0},ry={0},sx={0},sy={0};
        WeatherParticleMotion.advance(seed,speed,rx,ry,sx,sy,1e-8f,0,-1,true,false);
        assertTrue(rx[0]>=0&&rx[0]<1);
    }
    @Test public void invalidShapeAndInactiveWeatherDoNotMutate(){
        float[] seed={.1f,.2f},speed={1,1},rx=seed.clone(),ry=seed.clone(),sx=seed.clone(),sy=seed.clone();
        WeatherParticleMotion.advance(seed,speed,rx,ry,sx,sy,.25f,22,.8f,false,false);
        assertArrayEquals(seed,rx,0);assertArrayEquals(seed,sy,0);
        try{WeatherParticleMotion.advance(seed,speed,rx,ry,sx,new float[1],.1f,0,0,true,true);fail();}
        catch(IllegalArgumentException expected){}
        assertArrayEquals(seed,rx,0);assertArrayEquals(seed,sx,0);
        WeatherParticleMotion.advance(seed,speed,rx,ry,sx,sy,Float.NaN,0,0,true,true);
        assertArrayEquals(seed,rx,0);assertArrayEquals(seed,sy,0);
    }
}
