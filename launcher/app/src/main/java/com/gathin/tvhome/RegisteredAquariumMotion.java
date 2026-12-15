package com.gathin.tvhome;

/** Fixed normalized layout for the clean aquarium v2 master. */
final class RegisteredAquariumMotion {
    private static final float[] BACK={.12f,.29f,.42f,.65f,.82f,.92f};
    private static final float[] FRONT={.09f,.23f,.40f,.60f,.80f,.94f};
    private RegisteredAquariumMotion(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static void validate(float[] frame,int stride){
        if(frame==null||frame.length%stride!=0||frame.length/stride>64)
            throw new IllegalArgumentException("aquarium frame");
    }
    static void fish(float[] frame){
        validate(frame,5);
        for(int k=0;k<frame.length;k+=5){
            frame[k]=.32f+.36f*unit((frame[k]-.13f)/.74f);
            frame[k+1]=.18f+.32f*unit((frame[k+1]-.085f)/.67f);
        }
    }
    static void bubbles(float[] frame){
        validate(frame,4);
        for(int k=0;k<frame.length;k+=4){
            frame[k]=.33f+.34f*unit(frame[k]);
            frame[k+1]=.08f+.70f*unit(frame[k+1]);
        }
    }
    static float plantX(int i,boolean front){
        if(i<0||i>=BACK.length)throw new IllegalArgumentException("plant slot");
        return (front?FRONT:BACK)[i];
    }
}
