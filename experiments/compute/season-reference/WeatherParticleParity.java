package com.gathin.tvhome;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;

/** Actual Java weather kernel; independent deterministic fixtures for each step. */
public final class WeatherParticleParity {
    private static int seed;
    private static float next(){seed=seed*1664525+1013904223;return (seed>>>8)/16777216f;}
    public static void main(String[] args)throws Exception{
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out))){
            for(int n:new int[]{1,48,160,256})for(int fixture=0;fixture<32;fixture++){
                seed=0x9e3779b9^(n*17+fixture);
                float dt=next()*.3f,phase=next()*600,wind=next()*2-1;
                float[] origins=new float[n],speed=new float[n],rx=new float[n],ry=new float[n],sx=new float[n],sy=new float[n];
                for(int i=0;i<n;i++){
                    origins[i]=next();speed[i]=.5f+next();rx[i]=next();ry[i]=next();sx[i]=next();sy[i]=next();
                }
                WeatherParticleMotion.advance(origins,speed,rx,ry,sx,sy,dt,phase,wind,(fixture&1)!=0,(fixture&2)!=0);
                for(int i=0;i<n;i++){out.writeFloat(rx[i]);out.writeFloat(ry[i]);out.writeFloat(sx[i]);out.writeFloat(sy[i]);}
            }
        }
    }
}
