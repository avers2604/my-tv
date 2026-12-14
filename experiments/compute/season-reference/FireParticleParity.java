package com.gathin.tvhome;
import java.io.*;
public final class FireParticleParity {
    private static int seed;
    private static float next(){seed=seed*1664525+1013904223;return (seed>>>8)/16777216f;}
    public static void main(String[] args)throws Exception{
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out))){
            for(int n:new int[]{1,8,18,32})for(int fixture=0;fixture<64;fixture++){
                seed=0x9e3779b9^(n*17+fixture);
                float phase=next()*1200-300;
                float[] x=new float[n],y=new float[n],s=new float[n],a=new float[4*n];
                for(int i=0;i<n;i++){x[i]=next();y[i]=next();s[i]=.6f+next();}
                FireParticleMotion.sparks(x,y,s,n,phase,a);
                for(float v:a)out.writeFloat(v);
                for(int i=0;i<n;i++)out.writeFloat(FireParticleMotion.ember(phase,i,x[i]));
            }
        }
    }
}
