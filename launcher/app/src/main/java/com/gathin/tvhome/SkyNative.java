package com.gathin.tvhome;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Optional worker-only cloud preparation. Never called in the drawing loop. */
final class SkyNative {
    private SkyNative(){}
    static native int fillNative(ByteBuffer mask,ByteBuffer out,int width,int height,int frame);
    static final class Session {
        private final int[] weights;
        private final int width,height;
        private boolean nativeEnabled;
        private ByteBuffer mask,output;
        /** Caller must keep weights unchanged for the duration of this session. */
        Session(int[] weights,int width,int height,boolean preferNative){
            if(width<1||width>320||height<1||height>180||weights==null||weights.length!=width*height)
                throw new IllegalArgumentException("sky size");
            this.weights=weights;this.width=width;this.height=height;
            nativeEnabled=preferNative&&SeasonNative.available();
        }
        synchronized boolean fill(int[] out,int frame){
            if(out==null||out==weights||out.length!=weights.length||frame<0||frame>=PhotoNatureMotion.SKY_FRAMES)
                throw new IllegalArgumentException("sky buffer");
            if(nativeEnabled){
                try{
                    if(mask==null){
                        mask=ByteBuffer.allocateDirect(weights.length*4).order(ByteOrder.nativeOrder());
                        output=ByteBuffer.allocateDirect(weights.length*4).order(ByteOrder.nativeOrder());
                        mask.asIntBuffer().put(weights);
                    }
                    if(fillNative(mask,output,width,height,frame)==0){
                        output.asIntBuffer().get(out);return true;
                    }
                }catch(LinkageError|RuntimeException|OutOfMemoryError unavailable){}
                nativeEnabled=false;mask=null;output=null;
            }
            PhotoNatureMotion.fillSkyFrame(weights,out,width,height,frame);
            return false;
        }
    }
}
