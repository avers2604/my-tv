package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeatherSceneSelectionTest {
    @Test public void allWeatherConditionsPreserveEveryScene() {
        int[] codes={-1,0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,85,86,95,96,99};
        for(LiveSceneOptions.Scene scene:LiveSceneOptions.Scene.values())
            for(int code:codes)
                for(boolean legacyAuto:new boolean[]{false,true})
                    for(boolean weather:new boolean[]{false,true})
                        for(boolean fresh:new boolean[]{false,true})
                            assertSame(scene,WeatherSceneSelection.choose(scene,legacyAuto,weather,fresh,code));
    }
}
