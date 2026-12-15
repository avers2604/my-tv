package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientRefreshPolicyTest {
    @Test public void stableStaticPollDoesNotRedraw(){
        WeatherMotion.Target a=new WeatherMotion.Target(.2f,.3f,.4f,.5f,.6f,-.7f);
        WeatherMotion.Target b=new WeatherMotion.Target(.2f,.3f,.4f,.5f,.6f,-.7f);
        assertFalse(AmbientRefreshPolicy.redraw(false,true,true,false,false,false,false,a,b));
        for(int flag=0;flag<6;flag++){
            assertTrue(AmbientRefreshPolicy.redraw(flag==0,flag!=1,flag!=2,flag==3,flag==4,flag==5,false,a,b));
        }
        assertTrue(AmbientRefreshPolicy.redraw(false,true,true,false,false,false,true,a,b));
        assertTrue(AmbientRefreshPolicy.redraw(false,true,true,false,false,false,false,a,
            new WeatherMotion.Target(.2f,.3f,.4f,.5f,.6f,.7f)));
    }
    @Test public void duplicateVisibilityNotificationsDoNotResetActiveFrameClock(){
        assertFalse(AmbientRefreshPolicy.visibilityChanged(true,true,true));
        assertFalse(AmbientRefreshPolicy.visibilityChanged(true,false,false));
        assertTrue(AmbientRefreshPolicy.visibilityChanged(true,true,false));
        assertTrue(AmbientRefreshPolicy.visibilityChanged(true,false,true));
        assertTrue(AmbientRefreshPolicy.visibilityChanged(false,false,false));
        assertTrue(AmbientRefreshPolicy.visibilityChanged(false,true,true));
    }
}
