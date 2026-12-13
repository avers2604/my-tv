package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientCompatibilityTest {
    @Test public void shaderToggleIsIndependentOfHardwareTier(){
        assertFalse(GpuScenePolicy.enabled(34,false,true,false));
        assertTrue(GpuScenePolicy.enabled(34,false,true,true));
        assertFalse(GpuScenePolicy.enabled(32,false,true,true));
        assertFalse(GpuScenePolicy.enabled(34,true,true,true));
    }
    @Test public void resourceTrimKeepsCurrentAndPendingSceneFamilies(){
        assertTrue(AmbientResources.keep(AmbientResources.ART,LiveSceneOptions.Scene.AURORA,LiveSceneOptions.Scene.LAKE));
        assertTrue(AmbientResources.keep(AmbientResources.INDOOR,LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.WINDOW));
        assertTrue(AmbientResources.keep(AmbientResources.AQUARIUM,LiveSceneOptions.Scene.AQUARIUM,null));
        assertFalse(AmbientResources.keep(AmbientResources.AQUARIUM,LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.SPACE));
        assertFalse(AmbientResources.keep(AmbientResources.ART,LiveSceneOptions.Scene.FIREPLACE,null));
    }
    @Test public void shaderCacheKeptOnlyForMatchingScene(){
        assertTrue(AmbientResources.keep(AmbientResources.AURORA_GPU,LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.AURORA));
        assertFalse(AmbientResources.keep(AmbientResources.ABSTRACT_GPU,LiveSceneOptions.Scene.AURORA,null));
    }
}
