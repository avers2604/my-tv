package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AvProfilePolicyTest {
    @Test public void nightRecommendationHasPriorityInAutomaticMode() {
        assertEquals(AvProfilePolicy.NIGHT, AvProfilePolicy.recommend(AvProfilePolicy.TV, 22));
        assertEquals(AvProfilePolicy.NIGHT, AvProfilePolicy.recommend(AvProfilePolicy.CINEMA, 6));
        assertEquals(AvProfilePolicy.TV, AvProfilePolicy.recommend(AvProfilePolicy.TV, 7));
        assertEquals(AvProfilePolicy.CINEMA, AvProfilePolicy.recommend(AvProfilePolicy.CINEMA, 20));
        assertEquals(AvProfilePolicy.NIGHT, AvProfilePolicy.recommend(AvProfilePolicy.CINEMA, 21));
    }
    @Test public void userChosenGamingAndMusicAreNotOverriddenAtNight() {
        assertEquals(AvProfilePolicy.GAME, AvProfilePolicy.recommend(AvProfilePolicy.GAME, 23));
        assertEquals(AvProfilePolicy.MUSIC, AvProfilePolicy.recommend(AvProfilePolicy.MUSIC, 1));
    }
    @Test public void unknownChoiceFallsBackToTv() {
        assertEquals(AvProfilePolicy.TV, AvProfilePolicy.safe(-1));
        assertEquals(AvProfilePolicy.TV, AvProfilePolicy.safe(100));
        assertEquals(AvProfilePolicy.SPORT, AvProfilePolicy.safe(AvProfilePolicy.SPORT));
    }
}
