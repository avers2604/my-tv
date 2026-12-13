package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class GpuScenePolicyTest {
    @Test public void api33AndHardwareAccelerationRequired(){
        assertFalse(GpuScenePolicy.eligible(32,false,true));
        assertFalse(GpuScenePolicy.eligible(33,false,false));
        assertTrue(GpuScenePolicy.eligible(33,false,true));
        assertTrue(GpuScenePolicy.eligible(34,false,true));
    }
    @Test public void weakHardwareNeverUsesExperimentalShader(){
        assertFalse(GpuScenePolicy.eligible(34,true,true));
    }
}
