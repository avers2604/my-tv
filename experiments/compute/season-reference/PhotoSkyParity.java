package com.gathin.tvhome;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;

/** Actual Java cloud-frame path: write big-endian ARGB words to stdout. */
public final class PhotoSkyParity {
    public static void main(String[] args)throws Exception{
        int[][] sizes={{1,1},{67,43},{160,90},{320,180}};
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out))){
            for(int[] size:sizes){
                int w=size[0],h=size[1],seed=0x9e3779b9^(w*5+h);
                int[] mask=new int[w*h],pixels=new int[w*h];
                for(int i=0;i<mask.length;i++){
                    seed=seed*1664525+1013904223;mask[i]=seed;
                    if(i%11==0)mask[i]&=0x00ffffff;
                    if(i%13==0)mask[i]=0xffff0000;
                }
                for(int f=0;f<8;f++){
                    PhotoNatureMotion.fillSkyFrame(mask,pixels,w,h,f);
                    for(int pixel:pixels)out.writeInt(pixel);
                }
            }
        }
    }
}
