package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientLazyResourcesTest {
    @Test public void onlyWeatherScenesNeedLandscapeGeometryAndAtmosphere(){
        for(LiveSceneOptions.Scene scene:LiveSceneOptions.Scene.values()){
            boolean weather=!scene.artistic();
            assertEquals(weather,AmbientResources.keep(AmbientResources.ATMOSPHERE,scene,null));
            assertEquals(scene==LiveSceneOptions.Scene.LAKE||scene==LiveSceneOptions.Scene.WINDOW,
                AmbientResources.keep(AmbientResources.LANDSCAPE,scene,null));
            assertEquals(scene==LiveSceneOptions.Scene.CITY||scene==LiveSceneOptions.Scene.COAST,
                AmbientResources.keep(AmbientResources.BACKDROPS,scene,null));
        }
    }
    @Test public void keepOldAndNextWeatherResourcesOnlyWhileNeeded(){
        LiveSceneOptions.Scene lake=LiveSceneOptions.Scene.LAKE,city=LiveSceneOptions.Scene.CITY,fire=LiveSceneOptions.Scene.FIREPLACE;
        assertTrue(AmbientResources.keep(AmbientResources.LANDSCAPE,lake,city));
        assertTrue(AmbientResources.keep(AmbientResources.BACKDROPS,lake,city));
        assertFalse(AmbientCachePolicy.evict(true,false,false,AmbientResources.ATMOSPHERE,fire,city));
        assertTrue(AmbientCachePolicy.evict(true,false,false,AmbientResources.LANDSCAPE,city,city));
        assertTrue(AmbientCachePolicy.evict(false,true,false,AmbientResources.ATMOSPHERE,fire,fire));
        assertFalse(AmbientCachePolicy.evict(false,false,false,AmbientResources.ATMOSPHERE,fire,fire));
    }
}
