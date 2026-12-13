package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import io.github.avers2604.mytv.protocol.ConnectGrant;
import java.security.SecureRandom;
import java.util.*;

/** TV-side grant hashes only; no recoverable bearer secrets in preferences. */
final class ConnectTrustedPhones {
    private static final String KEY="hashes";
    static final int LIMIT=3;
    private final SharedPreferences prefs;
    ConnectTrustedPhones(Context c){prefs=c.getSharedPreferences("connect_trusted_phones",Context.MODE_PRIVATE);}
    private Set<String> entries(){
        Set<String> clean=new TreeSet<>();
        for(String raw:prefs.getStringSet(KEY,Collections.emptySet()))
            if(ConnectGrant.validDigest(raw))clean.add(raw);
        return clean;
    }
    List<String> list(){return new ArrayList<>(entries());}
    String issue(){
        Set<String> next=entries();
        if(next.size()>=LIMIT)return null;
        String secret=ConnectGrant.generate(new SecureRandom());
        if(!next.add(ConnectGrant.digest(secret)))return null;
        return prefs.edit().putStringSet(KEY,next).commit()?secret:null;
    }
    boolean allows(String secret){
        boolean allowed=false;
        for(String hash:entries()) allowed|=ConnectGrant.matches(secret,hash);
        return allowed;
    }
    boolean revoke(String digest){
        Set<String> next=entries();
        if(!next.remove(digest))return false;
        return prefs.edit().putStringSet(KEY,next).commit();
    }
}
