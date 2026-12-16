package com.gathin.tvhome;

/** Narrow seasonal permission for the two exact Lakhta photographic masters. */
final class RegisteredCitySeason {
    private RegisteredCitySeason(){}
    static boolean matches(String scene,String digest,int width,int height){
        return "city".equals(scene)&&(
            width==1600&&height==900&&"3fdc7182a3f7694a226d2564fb958d2813c2a8128647420e31609ba1b311b3a4".equals(digest)
            ||width==960&&height==540&&"0cbdc22a35990a943d851987b5a34f21a6c7c5c8cce4dcba567e8b8cf57ca834".equals(digest));
    }
    static boolean allows(float x,float y){
        if(!Float.isFinite(x)||!Float.isFinite(y))return false;
        return x>.82f&&x<.985f&&y>.667f&&y<.735f
            ||x>.12f&&x<.24f&&y>.715f&&y<.735f;
    }
}
