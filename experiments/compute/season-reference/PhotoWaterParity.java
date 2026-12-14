package com.gathin.tvhome;
import java.io.*;
public final class PhotoWaterParity {
    public static void main(String[] args)throws Exception{
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out))){
            for(PhotoWaterMotion.Profile p:PhotoWaterMotion.Profile.values())
                for(int[] s:new int[][]{{12,8},{24,16},{32,24}})
                    for(int i=0;i<32;i++){
                        float phase=i*19.25f,strength=(i%9)/8f;
                        float[] a=new float[2*(s[0]+1)*(s[1]+1)];
                        PhotoWaterMotion.mesh(p,a,s[0],s[1],phase,strength);
                        for(float v:a)out.writeFloat(v);
                    }
        }
    }
}
