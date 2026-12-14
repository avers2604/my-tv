package com.gathin.tvhome;
import java.io.*;
public final class AquariumParity {
    private static int seed;
    private static float next(){seed=seed*1664525+1013904223;return (seed>>>8)/16777216f;}
    public static void main(String[] args)throws Exception{
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out))){
            for(int n:new int[]{5,12,18,48})for(int fixture=0;fixture<32;fixture++){
                seed=0x9e3779b9^(n*17+fixture);
                float phase=next()*1200-300;
                float[] x=new float[n],y=new float[n],s=new float[n],f=new float[5*n],b=new float[4*n];
                for(int i=0;i<n;i++){x[i]=next();y[i]=next();s[i]=.65f+.7f*next();}
                AquariumBatch.fish(x,y,n,phase,f);AquariumBatch.bubbles(x,y,s,n,phase,b);
                for(float v:f)out.writeFloat(v);for(float v:b)out.writeFloat(v);
                float[] plant=new float[90];
                NaturalMotion.plantMesh(plant,4,8,phase,fixture,x[0],.65f);
                for(float v:plant)out.writeFloat(v);
            }
        }
    }
}
