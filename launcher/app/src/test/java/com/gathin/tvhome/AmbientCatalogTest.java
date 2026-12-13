package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientCatalogTest {
    @Test public void offersOnlyInstalledScenesAndAlwaysOffersSettings(){
        assertArrayEquals(new AmbientCatalog.Scene[]{AmbientCatalog.Scene.HOME_CLOCK,AmbientCatalog.Scene.BLACK_CLOCK,
            AmbientCatalog.Scene.LIVE_WEATHER,AmbientCatalog.Scene.LIVE_CITY,AmbientCatalog.Scene.LIVE_COAST,AmbientCatalog.Scene.LIVE_AURORA,AmbientCatalog.Scene.LIVE_SPACE,AmbientCatalog.Scene.LIVE_ABSTRACT,AmbientCatalog.Scene.LIVE_FIREPLACE,AmbientCatalog.Scene.LIVE_AQUARIUM,AmbientCatalog.Scene.LIVE_WINDOW,AmbientCatalog.Scene.SYSTEM_SETTINGS},AmbientCatalog.available(false));
        assertArrayEquals(new AmbientCatalog.Scene[]{AmbientCatalog.Scene.HOME_CLOCK,AmbientCatalog.Scene.BLACK_CLOCK,
            AmbientCatalog.Scene.LIVE_WEATHER,AmbientCatalog.Scene.LIVE_CITY,AmbientCatalog.Scene.LIVE_COAST,AmbientCatalog.Scene.LIVE_AURORA,AmbientCatalog.Scene.LIVE_SPACE,AmbientCatalog.Scene.LIVE_ABSTRACT,AmbientCatalog.Scene.LIVE_FIREPLACE,AmbientCatalog.Scene.LIVE_AQUARIUM,AmbientCatalog.Scene.LIVE_WINDOW,AmbientCatalog.Scene.WINTER_CABIN,AmbientCatalog.Scene.SYSTEM_SETTINGS},AmbientCatalog.available(true));
    }
    @Test public void onlyBlackClockOverridesSavedAppearance(){
        for(AmbientCatalog.Scene scene:AmbientCatalog.Scene.values())
            assertEquals(scene==AmbientCatalog.Scene.BLACK_CLOCK,AmbientCatalog.blackClock(scene.id));
        assertFalse(AmbientCatalog.blackClock(null));
        assertFalse(AmbientCatalog.blackClock("unknown"));
    }
}
