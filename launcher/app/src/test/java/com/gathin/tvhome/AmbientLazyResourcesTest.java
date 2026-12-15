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
    @Test public void noFadeBeforeRendererInitializationOrAfterSafeModeReset(){
        SceneFade fade=new SceneFade();
        fade.request(LiveSceneOptions.Scene.FIREPLACE,true);
        fade.request(LiveSceneOptions.Scene.LAKE,AmbientResources.animateTransition(false,true,true,false));
        assertEquals(LiveSceneOptions.Scene.LAKE,fade.current());
        assertEquals(0f,fade.opacity(),0f);
        for(int flags=0;flags<16;flags++)
            assertEquals(flags==7,AmbientResources.animateTransition((flags&1)!=0,(flags&2)!=0,(flags&4)!=0,(flags&8)!=0));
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
