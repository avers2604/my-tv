package com.gathin.tvhome;

import java.util.Random;

/** Exact seeded partial shuffle of eligible pixel ranks, without a mask-sized index array. */
final class PhotoLeafSelection {
    private PhotoLeafSelection(){}
    private static boolean eligible(int pixel){return (pixel>>>24)>200&&((pixel>>>8)&255)>200;}
    private static int lookup(int[] keys,int[] values,int used,int rank){
        for(int i=used-1;i>=0;i--)if(keys[i]==rank)return values[i];
        return rank;
    }
    static int[] select(int[] pixels,int limit){
        if(pixels==null||pixels.length>57600||limit<0||limit>12)throw new IllegalArgumentException("leaf selection");
        int count=0;
        for(int pixel:pixels)if(eligible(pixel))count++;
        int n=Math.min(count,limit);
        int[] result=new int[n];
        if(n==0)return result;
        int[] keys=new int[n],values=new int[n],ranks=new int[n];
        Random random=new Random(1909);
        for(int i=0;i<n;i++){
            int pick=i+random.nextInt(count-i);
            ranks[i]=lookup(keys,values,i,pick);
            keys[i]=pick;values[i]=lookup(keys,values,i,i);
        }
        int rank=0,remaining=n;
        for(int i=0;i<pixels.length&&remaining>0;i++)if(eligible(pixels[i])){
            for(int j=0;j<n;j++)if(ranks[j]==rank){result[j]=i;remaining--;break;}
            rank++;
        }
        return result;
    }
}
