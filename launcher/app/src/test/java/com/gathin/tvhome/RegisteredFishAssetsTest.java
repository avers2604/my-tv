package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegisteredFishAssetsTest {
    @Test public void rejectsUnknownOrInvalidSprites(){
        for(boolean weak:new boolean[]{false,true}){
            for(int i=-1;i<=3;i++){
                assertFalse(RegisteredFishAssets.accepts(weak,i,null));
                assertFalse(RegisteredFishAssets.accepts(weak,i,new byte[0]));
                assertFalse(RegisteredFishAssets.accepts(weak,i,new byte[]{1,2,3}));
                assertFalse(RegisteredFishAssets.accepts(weak,i,new byte[262145]));
            }
        }
    }
}
