package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;

public class SceneFadeTest {
    private static final LiveSceneOptions.Scene LAKE=LiveSceneOptions.Scene.LAKE, CITY=LiveSceneOptions.Scene.CITY,
        SPACE=LiveSceneOptions.Scene.SPACE;
    @Test public void initialSceneDoesNotFadeFromBlack(){
        SceneFade f=new SceneFade();f.request(LAKE,true);
        assertEquals(LAKE,f.current());assertEquals(0f,f.opacity(),0f);
    }
    @Test public void switchOccursOnlyAtFullyDarkMidpoint(){
        SceneFade f=new SceneFade();f.request(LAKE,true);f.request(CITY,true);
        f.advance(.4f);assertEquals(LAKE,f.current());assertEquals(.5f,f.opacity(),.0001f);
        f.advance(.4f);assertEquals(CITY,f.current());assertEquals(1f,f.opacity(),0f);
        f.advance(.4f);assertEquals(CITY,f.current());assertEquals(.5f,f.opacity(),.0001f);
        f.advance(.4f);assertEquals(0f,f.opacity(),0f);
    }
    @Test public void latestRequestWinsAndReversalFadesBack(){
        SceneFade f=new SceneFade();f.request(LAKE,true);f.request(CITY,true);f.advance(.4f);
        f.request(LAKE,true);f.advance(.4f);
        assertEquals(LAKE,f.current());assertEquals(0f,f.opacity(),0f);
        f.request(CITY,true);f.advance(.4f);f.request(SPACE,true);f.advance(.4f);
        assertEquals(SPACE,f.current());
    }
    @Test public void noMotionOrPreviewSwitchesImmediately(){
        SceneFade f=new SceneFade();f.request(LAKE,true);f.request(CITY,true);f.advance(.4f);
        f.request(SPACE,false);assertEquals(SPACE,f.current());assertEquals(0f,f.opacity(),0f);
    }
    @Test public void pausedOrInvalidDeltaDoesNotAdvance(){
        SceneFade f=new SceneFade();f.request(LAKE,true);f.request(CITY,true);f.advance(.4f);
        f.advance(0);f.advance(-1);f.advance(Float.NaN);
        assertEquals(LAKE,f.current());assertEquals(.5f,f.opacity(),.0001f);
    }
    @Test public void combinesShadeWithoutOffscreenBuffers(){
        assertEquals(90,SceneFade.combinedAlpha(90,0));
        assertEquals(255,SceneFade.combinedAlpha(90,1));
        assertEquals(173,SceneFade.combinedAlpha(90,.5f));
    }
}
