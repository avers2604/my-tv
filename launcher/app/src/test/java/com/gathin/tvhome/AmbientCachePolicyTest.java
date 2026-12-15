package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientCachePolicyTest {
    @Test public void onlyActiveAndPendingFamiliesAreProtectedWhenConstrained(){
        for(LiveSceneOptions.Scene active:LiveSceneOptions.Scene.values())
            for(LiveSceneOptions.Scene pending:LiveSceneOptions.Scene.values())
                for(int family=1;family<=5;family++){
                    assertFalse(AmbientCachePolicy.evict(false,false,false,family,active,pending));
                    boolean unused=!AmbientResources.keep(family,active,pending);
                    assertEquals(unused,AmbientCachePolicy.evict(true,false,false,family,active,pending));
                    assertEquals(unused,AmbientCachePolicy.evict(false,true,false,family,active,pending));
                    assertEquals(unused,AmbientCachePolicy.evict(false,false,true,family,active,pending));
                }
    }
    @Test public void opaqueFadeAndZeroAlphaDoNotNeedSceneDraw(){
        assertFalse(AmbientCachePolicy.drawScene(255));
        assertTrue(AmbientCachePolicy.drawScene(254));
        assertTrue(AmbientCachePolicy.drawScene(0));
        assertFalse(AmbientCachePolicy.drawAlpha(0f));
        assertFalse(AmbientCachePolicy.drawAlpha(.001f));
        assertTrue(AmbientCachePolicy.drawAlpha(.01f));
    }
}
