package com.gathin.tvhome;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Optional three-fish set registered to the clean aquarium master. */
final class RegisteredFishAssets {
    private static final String[] FULL={
        "d76648f66e6abc473327da48a95154d6f9b89fa83b67843bcf2492a3e836c063",
        "f659a9bf5da6f7e759c4e4f633b8ab49e61f72617f674b852fd9bf6dc626355b",
        "c871af68e802f673d440822971b9f8b51f92b00620a3844f1db01fee7cb3b4dc"};
    private static final String[] LITE={
        "24e7531f096e26c978978247819cf26fb36549ddb7b476173000b4dc889e2104",
        "00c63d9d52cfe35c41e6da08816fa153cb92c11b617136b5c08f9db971f74652",
        "fbfd9207c3229441e41e4a9abecdd567943fd8b6543a19e6b66f1e30a91abefc"};
    private RegisteredFishAssets(){}
    static boolean accepts(boolean weak,int slot,byte[] data){
        if(slot<0||slot>=3||data==null||data.length==0||data.length>256*1024)return false;
        try{
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(data);
            String expected=(weak?LITE:FULL)[slot];
            for(int i=0;i<digest.length;i++){
                if(Character.forDigit((digest[i]>>>4)&15,16)!=expected.charAt(i*2)
                    ||Character.forDigit(digest[i]&15,16)!=expected.charAt(i*2+1))return false;
            }
            return true;
        }catch(NoSuchAlgorithmException unavailable){return false;}
    }
}
