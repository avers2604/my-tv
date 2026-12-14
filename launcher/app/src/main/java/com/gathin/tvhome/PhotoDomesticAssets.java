package com.gathin.tvhome;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Explicit local test pack: checksums detect mismatches, not provenance or visual quality. */
final class PhotoDomesticAssets {
    private PhotoDomesticAssets(){}
    static byte[] read(File directory,String name,int limit){
        if(directory==null||name==null||limit<=0||!name.matches("[a-z][a-z0-9_-]*\\.webp"))return null;
        try{
            File root=directory.getCanonicalFile();
            byte[] expected=bounded(root,name+".sha256",66);
            if(expected==null)return null;
            String hash=new String(expected,StandardCharsets.US_ASCII).trim();
            if(!hash.matches("[0-9a-f]{64}"))return null;
            byte[] data=bounded(root,name,limit);
            if(data==null)return null;
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder hex=new StringBuilder(64);
            for(byte b:digest){hex.append(Character.forDigit((b>>>4)&15,16));hex.append(Character.forDigit(b&15,16));}
            return hash.contentEquals(hex)?data:null;
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    private static byte[] bounded(File root,String name,int limit)throws Exception{
        File file=new File(root,name);
        if(!file.getCanonicalFile().equals(file)||!file.isFile()||file.length()<=0||file.length()>limit)return null;
        try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[Math.min(8192,limit)];int n;
            while((n=in.read(buffer))!=-1){if(n>limit-out.size())return null;out.write(buffer,0,n);}
            return out.toByteArray();
        }
    }
}
