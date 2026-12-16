package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeatherTransitionTest {
    @Test public void monotonicAndIndependentOfFrameRate(){
        for(WeatherTransition.Channel c:WeatherTransition.Channel.values()){
            float lo=c==WeatherTransition.Channel.WIND?-1:0;
            for(float from:new float[]{lo,.25f,.75f,1})for(float target:new float[]{lo,.25f,.75f,1}){
                float a=from,b=from;
                for(int i=0;i<120;i++){
                    float next=WeatherTransition.step(c,a,target,.05f);
                    assertTrue(next>=Math.min(a,target)&&next<=Math.max(a,target));a=next;
                }
                for(int i=0;i<24;i++)b=WeatherTransition.step(c,b,target,.25f);
                assertEquals(a,b,.00025f);
            }
        }
    }
    @Test public void retargetAndInvalidInputsAreSafe(){
        WeatherTransition.Channel c=WeatherTransition.Channel.RAIN;
        float a=WeatherTransition.step(c,.5f,1,.05f),b=WeatherTransition.step(c,a,0,.05f);
        assertTrue(b<a&&b>0);
        assertEquals(a,WeatherTransition.step(c,a,0,0),0);
        assertEquals(a,WeatherTransition.step(c,a,Float.NaN,.1f),0);
        assertEquals(a,WeatherTransition.step(c,a,0,Float.NaN),0);
        assertEquals(WeatherTransition.step(c,a,0,.25f),WeatherTransition.step(c,a,0,100),0);
        assertTrue(WeatherTransition.step(c,0,1,.1f)>WeatherTransition.step(WeatherTransition.Channel.NIGHT,0,1,.1f));
    }
    @Test public void reachesExactTargetAndSupportsSignedWind(){
        for(WeatherTransition.Channel c:WeatherTransition.Channel.values()){
            float lo=c==WeatherTransition.Channel.WIND?-1:0,v=lo;
            for(int i=0;i<4000;i++)v=WeatherTransition.step(c,v,1,.25f);
            assertEquals(1,v,0);
            for(int i=0;i<4000;i++)v=WeatherTransition.step(c,v,lo,.25f);
            assertEquals(lo,v,0);
        }
    }
}
