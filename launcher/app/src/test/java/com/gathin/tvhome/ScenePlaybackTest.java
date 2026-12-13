package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class ScenePlaybackTest {
    @Test public void favoritesAreValidatedAndStable(){
        Set<String> ids=new HashSet<>(Arrays.asList("live_space","invalid","live_weather"));
        assertArrayEquals(new LiveSceneOptions.Scene[]{LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.SPACE},ScenePlayback.favorites(ids));
        assertEquals(9,ScenePlayback.favorites(null).length);
        assertEquals(0,ScenePlayback.favorites(Collections.emptySet()).length);
    }
    @Test public void rotationDoesNotRepeatWhenAlternativesExist(){
        ScenePlayback.Session s=new ScenePlayback.Session(new Random(5));
        LiveSceneOptions.Scene[] pool={LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.SPACE};
        s.visibility(true,100);
        assertEquals(LiveSceneOptions.Scene.LAKE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,100));
        assertEquals(LiveSceneOptions.Scene.SPACE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,300100));
        assertEquals(LiveSceneOptions.Scene.LAKE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,600100));
    }
    @Test public void hiddenTimeDoesNotAdvanceRotation(){
        ScenePlayback.Session s=new ScenePlayback.Session(new Random(1));
        LiveSceneOptions.Scene[] pool={LiveSceneOptions.Scene.LAKE,LiveSceneOptions.Scene.SPACE};
        s.visibility(true,100);
        assertEquals(LiveSceneOptions.Scene.LAKE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,100));
        s.visibility(false,120100);
        s.visibility(true,900100);
        assertEquals(LiveSceneOptions.Scene.LAKE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,900100));
        assertEquals(LiveSceneOptions.Scene.SPACE,s.pick(pool,LiveSceneOptions.Scene.LAKE,5,1080100));
    }
    @Test public void emptyPoolAndInvalidIntervalAreSafe(){
        ScenePlayback.Session s=new ScenePlayback.Session(new Random(1));
        assertEquals(LiveSceneOptions.Scene.CITY,s.pick(new LiveSceneOptions.Scene[0],LiveSceneOptions.Scene.CITY,0,1));
        assertEquals(15,ScenePlayback.interval(0));
        assertEquals(60,ScenePlayback.interval(60));
    }
    @Test public void scheduleIncludesStartAndExcludesEnd(){
        assertFalse(ScenePlayback.day(419,420,1140));
        assertTrue(ScenePlayback.day(420,420,1140));
        assertFalse(ScenePlayback.day(1140,420,1140));
        assertTrue(ScenePlayback.day(60,1200,360));
        assertFalse(ScenePlayback.day(600,1200,360));
        assertFalse(ScenePlayback.day(500,500,500));
    }
}
