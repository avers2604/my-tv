package com.gathin.tvhome;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Optional second plant sprite for the registered aquarium. */
final class RegisteredPlantAssets {
    private static final String FULL="c9bd32367c9f0fd0e3a0a4a144f146b5627e6c999c99cf785046c6eba0c0097c";
    private static final String LITE="9eb35a3b465bb1ff70ad82cba88e1e859c804cc3fe450825811d16a3a7592eb6";
    private RegisteredPlantAssets(){}
    static boolean accepts(boolean weak,byte[] data){
        if(data==null||data.length==0||data.length>256*1024)return false;
        try{
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(data);
            String expected=weak?LITE:FULL;
            for(int i=0;i<digest.length;i++){
                if(Character.forDigit((digest[i]>>>4)&15,16)!=expected.charAt(i*2)
                    ||Character.forDigit(digest[i]&15,16)!=expected.charAt(i*2+1))return false;
            }
            return true;
        }catch(NoSuchAlgorithmException unavailable){return false;}
    }
    static int slot(boolean weak,int index){
        if(index<0||index>=(weak?3:6))throw new IllegalArgumentException("plant slot");
        return weak?(index==2?5:index*2):index;
    }
}
