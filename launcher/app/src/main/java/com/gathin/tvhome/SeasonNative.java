package com.gathin.tvhome;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/** Debug-only optional native seasonal grading. All staging buffers are private to the worker. */
final class SeasonNative {
    static final int BAND=8;
    private SeasonNative(){}
    private static final class Loader {
        static final boolean AVAILABLE=load();
        private static boolean load(){
            try{System.loadLibrary("mytv_compute_jni");return true;}
            catch(LinkageError|SecurityException unavailable){return false;}
        }
    }
    static boolean available(){return Loader.AVAILABLE;}
    static native int gradeNative(ByteBuffer pixels,ByteBuffer mask,int scene,int season,
                                  int width,int height,int start,int rows);
    static final class Session {
        private final String scene;
        private final int profile,season,width,height,capacity;
        private boolean nativeEnabled;
        private ByteBuffer pixels,mask;
        private IntBuffer pixelInts,maskInts;
        Session(String scene,int season,int width,int height,boolean preferNative){
            if(!PhotoSeasonPixels.supports(scene)||season<1||season>4||width<1||width>1600||height<1||height>900)
                throw new IllegalArgumentException("season dimensions");
            this.scene=scene;this.season=season;this.width=width;this.height=height;
            profile="lake".equals(scene)?0:"city".equals(scene)?1:"coast".equals(scene)?2:3;
            capacity=width*Math.min(BAND,height);
            nativeEnabled=preferNative&&Loader.AVAILABLE;
        }
        int capacity(){return capacity;}
        /** Return true for a successful native band. Failure never publishes partially graded pixels. */
        synchronized boolean grade(int[] source,int[] weights,int start,int rows){
            if(source==null||weights==null||source==weights||source.length!=capacity||weights.length!=capacity
                    ||rows<1||rows>BAND||start<0||start>height-rows)throw new IllegalArgumentException("season band");
            int count=width*rows;
            if(nativeEnabled){
                try{
                    if(pixels==null){
                        pixels=ByteBuffer.allocateDirect(capacity*4).order(ByteOrder.nativeOrder());
                        mask=ByteBuffer.allocateDirect(capacity*4).order(ByteOrder.nativeOrder());
                        pixelInts=pixels.asIntBuffer();maskInts=mask.asIntBuffer();
                    }
                    pixelInts.clear();pixelInts.put(source,0,count);
                    maskInts.clear();maskInts.put(weights,0,count);
                    if(gradeNative(pixels,mask,profile,season,width,height,start,rows)==0){
                        pixelInts.position(0);pixelInts.get(source,0,count);return true;
                    }
                }catch(LinkageError|RuntimeException|OutOfMemoryError unavailable){}
                nativeEnabled=false;pixels=null;mask=null;pixelInts=null;maskInts=null;
            }
            for(int y=0;y<rows;y++)for(int x=0;x<width;x++){
                int k=y*width+x;
                source[k]=PhotoSeasonPixels.apply(scene,season,source[k],weights[k],
                    (x+.5f)/width,(start+y+.5f)/height);
            }
            return false;
        }
    }
}
