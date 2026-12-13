package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.*;

public class LandscapeSeasonTest {
    @Test public void northernAndSouthernSeasonsAreOpposite(){
        assertEquals(LandscapeSeason.WINTER,LandscapeSeason.at(60,12));
        assertEquals(LandscapeSeason.SUMMER,LandscapeSeason.at(-60,12));
        assertEquals(LandscapeSeason.SPRING,LandscapeSeason.at(60,3));
        assertEquals(LandscapeSeason.AUTUMN,LandscapeSeason.at(-60,3));
        assertEquals(LandscapeSeason.AUTUMN,LandscapeSeason.at(60,10));
        assertEquals(LandscapeSeason.SUMMER,LandscapeSeason.at(60,6));
    }
    @Test public void unknownOrTropicalLocationUsesNeutralPalette(){
        assertEquals(LandscapeSeason.NEUTRAL,LandscapeSeason.at(Double.NaN,12));
        assertEquals(LandscapeSeason.NEUTRAL,LandscapeSeason.at(10,12));
        assertEquals(LandscapeSeason.NEUTRAL,LandscapeSeason.at(91,12));
        assertEquals(LandscapeSeason.NEUTRAL,LandscapeSeason.at(60,13));
    }
    @Test public void selectedCityDateAndInvalidZoneFallback(){
        Instant instant=Instant.parse("2026-03-01T00:30:00Z");
        assertEquals(2,LandscapeSeason.month(instant,"America/New_York",ZoneOffset.UTC));
        assertEquals(3,LandscapeSeason.month(instant,"Europe/Moscow",ZoneOffset.UTC));
        assertEquals(3,LandscapeSeason.month(instant,"bad zone",ZoneOffset.UTC));
    }
    @Test public void onlyWeakHardwareReducesTreeBudget(){
        assertEquals(18,LandscapeSeason.treeCount(false));
        assertEquals(6,LandscapeSeason.treeCount(true));
        assertTrue(LandscapeSeason.WINTER.snow>LandscapeSeason.SUMMER.snow);
    }
}
