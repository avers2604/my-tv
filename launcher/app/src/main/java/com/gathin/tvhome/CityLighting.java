package com.gathin.tvhome;

/** Decorative lighting is driven by the existing normalized day/night and fog state. */
final class CityLighting {
    private CityLighting(){}
    static int alpha(float night,float fog){
        return Math.round(220*AtmospherePolicy.unit(night)*(1-.65f*AtmospherePolicy.unit(fog)));
    }
    static int blocks(boolean weak){return weak?12:24;}
    static int lamps(boolean weak){return weak?6:16;}
}
