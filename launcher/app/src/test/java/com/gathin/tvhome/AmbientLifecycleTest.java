package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientLifecycleTest {
    @Test public void onlyVisibleFocusedInteractiveSceneRuns(){
        assertTrue(AmbientLifecycle.running(true,true,true,true,true,true));
        assertFalse(AmbientLifecycle.running(false,true,true,true,true,true));
        assertFalse(AmbientLifecycle.running(true,false,true,true,true,true));
        assertFalse(AmbientLifecycle.running(true,true,false,true,true,true));
        assertFalse(AmbientLifecycle.running(true,true,true,false,true,true));
        assertFalse(AmbientLifecycle.running(true,true,true,true,false,true));
        assertFalse(AmbientLifecycle.running(true,true,true,true,true,false));
    }
    @Test public void liveMotionPreferenceIsSeparateFromForcedUiLite(){
        assertTrue(AmbientLifecycle.motion(true,false,false));
        assertFalse(AmbientLifecycle.motion(false,false,false));
        assertFalse(AmbientLifecycle.motion(true,true,false));
        assertTrue(AmbientLifecycle.motion(false,true,true));
    }
    @Test public void previewAppliesOnlyOnMatchingUncancelledFreshKey(){
        assertTrue(AmbientLifecycle.applyKey(23,23,false));
        assertFalse(AmbientLifecycle.applyKey(-1,23,false));
        assertFalse(AmbientLifecycle.applyKey(23,66,false));
        assertFalse(AmbientLifecycle.applyKey(23,23,true));
    }
}
