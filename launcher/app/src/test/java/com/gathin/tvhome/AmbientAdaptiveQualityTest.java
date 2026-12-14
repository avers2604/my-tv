package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientAdaptiveQualityTest {
    @Test public void sustainedOverloadAndSlowRecovery(){
        AmbientAdaptiveQuality q=new AmbientAdaptiveQuality(false);
        for(int i=1;i<=11;i++)q.record(i*60L,28_000_000,60);
        assertEquals(33,q.periodMs());
        q.record(720,28_000_000,60);
        assertEquals(50,q.periodMs());
        for(int i=1;i<=119;i++)q.record(720+i*50L,4_000_000,50);
        assertEquals(50,q.periodMs());
        for(int i=120;i<=401;i++)q.record(720+i*50L,4_000_000,50);
        assertEquals(33,q.periodMs());
    }
    @Test public void thermalAndPowerFloorsAreImmediateAndSticky(){
        AmbientAdaptiveQuality q=new AmbientAdaptiveQuality(false);
        q.conditions(3,false,false);
        assertEquals(100,q.periodMs());assertFalse(q.expensive());
        q.conditions(4,false,false);
        assertEquals(200,q.periodMs());
        for(int i=1;i<=300;i++)q.record(i*200L,1_000_000,200);
        assertEquals(200,q.periodMs());
        q.conditions(0,true,false);
        long now=60_000;
        for(int i=0;i<800;i++){
            int interval=q.periodMs();now+=interval;q.record(now,1_000_000,interval);
        }
        assertEquals(66,q.periodMs());assertTrue(q.reduced());
        q.conditions(0,false,true);assertEquals(66,q.periodMs());
    }
    @Test public void weakBaselineAndFocusDiscontinuities(){
        AmbientAdaptiveQuality lite=new AmbientAdaptiveQuality(true);
        for(int i=1;i<=1000;i++)lite.record(i*66L,1_000_000,66);
        assertEquals(66,lite.periodMs());
        AmbientAdaptiveQuality q=new AmbientAdaptiveQuality(false);
        for(int i=1;i<=1000;i++)q.record(i*1000L,999_000_000,1000);
        assertEquals(33,q.periodMs());
        for(int i=1;i<=11;i++)q.record(i*60L,30_000_000,60);
        q.breakSequence();q.record(720,30_000_000,60);
        assertEquals(33,q.periodMs());
    }
    @Test public void unknownThermalReadingDoesNotLiftSafetyFloor(){
        AmbientAdaptiveQuality q=new AmbientAdaptiveQuality(false);
        q.conditions(4,false,false);
        assertEquals(200,q.periodMs());
        q.conditions(-1,false,false);
        long now=0;
        for(int i=0;i<1000;i++){
            int p=q.periodMs();now+=p;q.record(now,1_000_000,p);
            assertEquals(200,q.periodMs());
        }
        q.conditions(0,false,false);
        for(int i=0;i<4000;i++){
            int p=q.periodMs();now+=p;q.record(now,1_000_000,p);
        }
        assertEquals(33,q.periodMs());
    }
    @Test public void particleBudgetsNeverExceedOriginal(){
        for(int tier=0;tier<=4;tier++){
            AmbientAdaptiveQuality q=new AmbientAdaptiveQuality(false);
            q.conditions(tier,false,false);
            for(int i=0;i<200;i++){
                assertTrue(q.detailCount(i)<=i);assertTrue(q.detailCount(i)>=0);
            }
        }
    }
}
