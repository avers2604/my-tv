package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class AmbientWorkloadPolicyTest {
    @Test public void optionalEffectsAreReducedOnlyAtHighPressure(){
        for(int count=0;count<=80;count++){
            for(int tier=0;tier<=2;tier++)
                assertEquals(count,AmbientWorkloadPolicy.optionalCount(count,tier));
            assertEquals((count+1)/2,AmbientWorkloadPolicy.optionalCount(count,3));
            assertEquals((count+2)/3,AmbientWorkloadPolicy.optionalCount(count,4));
        }
        assertEquals(0,AmbientWorkloadPolicy.optionalCount(-1,4));
        assertEquals(16,AmbientWorkloadPolicy.optionalCount(48,4));
        assertEquals(6,AmbientWorkloadPolicy.optionalCount(18,4));
    }
    @Test public void staticScenesPollLessOftenWithoutSlowingBenchmarks(){
        assertEquals(5000,AmbientWorkloadPolicy.pollMs(true,false));
        assertEquals(5000,AmbientWorkloadPolicy.pollMs(true,true));
        assertEquals(5000,AmbientWorkloadPolicy.pollMs(false,true));
        assertEquals(60000,AmbientWorkloadPolicy.pollMs(false,false));
    }
}
