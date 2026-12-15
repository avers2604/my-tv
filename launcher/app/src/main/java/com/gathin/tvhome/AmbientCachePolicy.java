package com.gathin.tvhome;

/** Bound inactive renderer retention without evicting either side of a scene transition. */
final class AmbientCachePolicy {
    private AmbientCachePolicy(){}
    static boolean evict(boolean weak,boolean lowMemory,boolean hidden,int family,
                         LiveSceneOptions.Scene active,LiveSceneOptions.Scene pending){
        return (weak||lowMemory||hidden)&&!AmbientResources.keep(family,active,pending);
    }
    static boolean drawScene(int shade){return shade<255;}
    static boolean drawAlpha(float opacity){return Math.round(255*opacity)>0;}
}
