package com.gathin.tvhome;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoLeafSelectionTest {
    private static int[] legacy(int[] pixels,int limit){
        int count=0;
        for(int p:pixels)if((p>>>24)>200&&((p>>>8)&255)>200)count++;
        int[] eligible=new int[count];int k=0;
        for(int i=0;i<pixels.length;i++)if((pixels[i]>>>24)>200&&((pixels[i]>>>8)&255)>200)eligible[k++]=i;
        int[] selected=new int[Math.min(count,limit)];Random random=new Random(1909);
        for(int i=0;i<selected.length;i++){
            int pick=i+random.nextInt(count-i),v=eligible[pick];
            eligible[pick]=eligible[i];eligible[i]=v;selected[i]=v;
        }
        return selected;
    }
    @Test public void sparseShuffleExactlyMatchesLegacy(){
        Random rng=new Random(32);
        for(int size:new int[]{0,1,5,12,17,14400,57600}){
            int[] mask=new int[size];
            for(int density:new int[]{0,1,25,100}){
                for(int i=0;i<size;i++)mask[i]=rng.nextInt(100)<density?0xff00ff00:rng.nextInt()&0x00ffffff;
                for(int limit:new int[]{0,5,12})assertArrayEquals(legacy(mask,limit),PhotoLeafSelection.select(mask,limit));
            }
        }
    }
    @Test public void rejectsUnboundedInputs(){
        try{PhotoLeafSelection.select(new int[0],13);fail();}catch(IllegalArgumentException expected){}
        try{PhotoLeafSelection.select(new int[57601],5);fail();}catch(IllegalArgumentException expected){}
    }
}
