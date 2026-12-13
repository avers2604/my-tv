package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class ArtisticScenePolicyTest {
    @Test public void artisticScenesAreStableAndWeatherIndependent(){
        for(String id:new String[]{"live_aurora","live_space","live_abstract"}){
            assertTrue(LiveSceneOptions.isScene(id));
            assertTrue(LiveSceneOptions.scene(id).artistic());
        }
        assertFalse(LiveSceneOptions.Scene.LAKE.artistic());
        assertFalse(LiveSceneOptions.Scene.CITY.artistic());
        assertFalse(LiveSceneOptions.Scene.COAST.artistic());
    }
    @Test public void lowerGeometryBudgetOnlyForWeakDevices(){
        assertEquals(3,ArtisticScenePolicy.ribbons(true));
        assertEquals(7,ArtisticScenePolicy.ribbons(false));
        assertTrue(ArtisticScenePolicy.samples(false)>ArtisticScenePolicy.samples(true));
        assertTrue(ArtisticScenePolicy.stars(false)>ArtisticScenePolicy.stars(true));
    }
    @Test public void phaseWrapIsContinuousAtCycleBoundary(){
        assertEquals(0f,ArtisticScenePolicy.advance(0f,0f),0f);
        assertEquals(.25f,ArtisticScenePolicy.advance(599.75f,.5f),.0001f);
        assertEquals(599.75f,ArtisticScenePolicy.advance(599.75f,-1f),0f);
        assertEquals(1f,ArtisticScenePolicy.advance(1f,Float.NaN),0f);
    }
}
