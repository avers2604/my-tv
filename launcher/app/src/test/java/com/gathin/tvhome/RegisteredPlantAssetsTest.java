package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredPlantAssetsTest {
    @Test public void distributesLiteSlotsAcrossTank(){
        assertEquals(0,RegisteredPlantAssets.slot(true,0));
        assertEquals(2,RegisteredPlantAssets.slot(true,1));
        assertEquals(5,RegisteredPlantAssets.slot(true,2));
        for(int i=0;i<6;i++)assertEquals(i,RegisteredPlantAssets.slot(false,i));
        try{RegisteredPlantAssets.slot(true,3);fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void rejectsUnknownOrInvalidTexture(){
        for(boolean weak:new boolean[]{false,true}){
            assertFalse(RegisteredPlantAssets.accepts(weak,null));
            assertFalse(RegisteredPlantAssets.accepts(weak,new byte[0]));
            assertFalse(RegisteredPlantAssets.accepts(weak,new byte[]{1,2,3}));
            assertFalse(RegisteredPlantAssets.accepts(weak,new byte[262145]));
        }
    }
}
