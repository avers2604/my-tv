package com.gathin.tvhome;

/** Retain both the displayed scene and the pending fade target under memory pressure. */
final class AmbientResources {
    static final int ART=1,INDOOR=2,AQUARIUM=3,AURORA_GPU=4,ABSTRACT_GPU=5;
    static final int ATMOSPHERE=6,LANDSCAPE=7,BACKDROPS=8;
    private AmbientResources(){}
    static boolean animateTransition(boolean initialized,boolean visible,boolean motion,boolean preview){
        return initialized&&visible&&motion&&!preview;
    }
    static boolean keep(int family,LiveSceneOptions.Scene current,LiveSceneOptions.Scene pending){
        return uses(family,current)||uses(family,pending);
    }
    private static boolean uses(int family,LiveSceneOptions.Scene scene){
        if(scene==null)return false;
        switch(family){
            case ART:return scene==LiveSceneOptions.Scene.AURORA||scene==LiveSceneOptions.Scene.SPACE||scene==LiveSceneOptions.Scene.ABSTRACT;
            case INDOOR:return scene==LiveSceneOptions.Scene.FIREPLACE||scene==LiveSceneOptions.Scene.WINDOW;
            case AQUARIUM:return scene==LiveSceneOptions.Scene.AQUARIUM;
            case AURORA_GPU:return scene==LiveSceneOptions.Scene.AURORA;
            case ABSTRACT_GPU:return scene==LiveSceneOptions.Scene.ABSTRACT;
            case ATMOSPHERE:return !scene.artistic();
            case LANDSCAPE:return scene==LiveSceneOptions.Scene.LAKE||scene==LiveSceneOptions.Scene.WINDOW;
            case BACKDROPS:return scene==LiveSceneOptions.Scene.CITY||scene==LiveSceneOptions.Scene.COAST;
            default:return false;
        }
    }
}
