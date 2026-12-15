package com.gathin.tvhome;

/** Color-selective light modulation; geometry and base image never move. */
final class PhotoLightMotion {
    enum Kind { AURORA, SPACE, ABSTRACT }
    private PhotoLightMotion() {}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float smooth(float x){x=unit(x);return x*x*(3-2*x);}
    static int pixel(Kind kind,int rgb,float x,float y,int band){
        return pixel(kind,rgb,x,y,band,false);
    }
    static int pixel(Kind kind,int rgb,float x,float y,int band,boolean registeredV2){
        int r=(rgb>>>16)&255,g=(rgb>>>8)&255,b=rgb&255;
        if(registeredV2&&kind==Kind.SPACE)return spacePixel(r,g,b,x,y,band);
        if(registeredV2&&kind==Kind.ABSTRACT)return abstractPixel(r,g,b,x,y,band);
        int high=Math.max(r,Math.max(g,b)),low=Math.min(r,Math.min(g,b));
        float weight;
        switch(kind){
            case AURORA:
                float sky=1-smooth((y-.27f)/.08f);
                float reflection=smooth((y-.65f)/.08f)*(1-smooth((y-.83f)/.08f));
                float green=smooth((g-Math.max(r,b)-8)/65f)*smooth((g-45)/100f);
                if(registeredV2){
                    // Conservative interior sky and water, leaving a gap at the mountain/forest line.
                    sky=smooth((x-.26f)/.08f)*(1-smooth((y-.45f)/.06f));
                    reflection=smooth((x-.45f)/.08f)*smooth((.78f-x)/.08f)
                        *smooth((y-.73f)/.04f)*smooth((.83f-y)/.04f);
                    float purple=smooth((Math.min(r,b)-g-12)/65f)*smooth((b-45)/100f);
                    weight=Math.max(green,purple)*sky+.55f*green*reflection;
                }else weight=green*Math.max(sky,.55f*reflection);
                break;
            case SPACE:
                weight=smooth((high-low-20)/80f)*smooth((high-45)/120f)*(1-smooth((high-220)/35f));
                break;
            default:
                weight=smooth((high-100)/120f)*(.3f+.7f*smooth((high-low)/100f));
        }
        float split=smooth((x-.25f)/.5f);
        int a=Math.round(110*weight*(band==0?1-split:split));
        if(a==0)return 0;
        return (a<<24)|(Math.min(255,r+65)<<16)|(Math.min(255,g+65)<<8)|Math.min(255,b+65);
    }
    // Calibrated to the registered orbital master, not the legacy SPACE artwork.
    private static int spacePixel(int r,int g,int b,float x,float y,int band){
        if(!Float.isFinite(x)||!Float.isFinite(y)||x<0||x>1||y<0||y>1||band<0||band>1)return 0;
        if(x>.57f&&x<.74f&&y<.62f)return 0; // keep the baked sunrise stable
        float horizon=.394f+.73f*(x-.30f)*(x-.30f);
        float weight;
        int cap;
        if(band==0){
            // Warm city lights only, safely inside the planetary disc.
            weight=smooth((r-g-12)/55f)*smooth((g-b-12)/55f)*smooth((r-90)/120f)
                *smooth((y-Math.max(.53f,horizon+.08f))/.06f);
            cap=48;
        }else{
            // Blue atmosphere only, not the star field, station or moon.
            weight=smooth((b-g-18)/65f)*smooth((g-r-12)/60f)*smooth((b-65)/130f)
                *(1-smooth(Math.abs(y-horizon)/.038f));
            cap=60;
        }
        int a=Math.round(cap*weight);
        return a==0?0:(a<<24)|(Math.min(255,r+48)<<16)|(Math.min(255,g+48)<<8)|Math.min(255,b+48);
    }
    // Hue-separated lighting, with subdued reflection and preserved bright neutral cores.
    private static int abstractPixel(int r,int g,int b,float x,float y,int band){
        if(!Float.isFinite(x)||!Float.isFinite(y)||x<0||x>1||y<0||y>1||band<0||band>1)return 0;
        int high=Math.max(r,Math.max(g,b)),low=Math.min(r,Math.min(g,b));
        float hue=band==0?smooth((b-r-8)/55f):smooth((r-b-8)/55f);
        float weight=hue*smooth((high-50)/100f)*smooth((high-low-20)/80f)
            *(1-smooth((low-170)/60f))*(1-.45f*smooth((y-.64f)/.12f));
        int a=Math.round(80*weight);
        return a==0?0:(a<<24)|(Math.min(255,r+48)<<16)|(Math.min(255,g+48)<<8)|Math.min(255,b+48);
    }
    static int alpha(Kind kind,int band,float phase,float strength){
        if(!Float.isFinite(phase))phase=0;
        double t=2*Math.PI*(phase%600)/600;
        int cycles=kind==Kind.AURORA?45:kind==Kind.SPACE?12:30;
        double wave=.5+.5*Math.sin(t*cycles+band*2.1);
        return Math.round((float)(255*unit(strength)*(.18+.82*wave)));
    }
}
