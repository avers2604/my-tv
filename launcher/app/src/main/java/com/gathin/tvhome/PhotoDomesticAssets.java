package com.gathin.tvhome;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Checked photo bytes from local files or packaged assets; checksums are not signatures. */
final class PhotoDomesticAssets {
    interface Opener { InputStream open(String name) throws IOException; }
    private PhotoDomesticAssets(){}
    static byte[] read(File directory,String name,int limit){
        if(directory==null)return null;
        try{
            File root=directory.getCanonicalFile();
            return readSource(n->{
                File file=new File(root,n);
                if(!file.getCanonicalFile().equals(file)||!file.isFile())throw new IOException("invalid asset path");
                return new FileInputStream(file);
            },name,limit);
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    static byte[] readSource(Opener source,String name,int limit){
        if(source==null||name==null||limit<=0||limit>1024*1024||!name.matches("[a-z][a-z0-9_-]*\\.webp"))return null;
        try{
            byte[] expected=bounded(source,name+".sha256",66);
            if(expected==null)return null;
            String hash=new String(expected,StandardCharsets.US_ASCII).trim();
            if(!hash.matches("[0-9a-f]{64}"))return null;
            byte[] data=bounded(source,name,limit);
            if(data==null)return null;
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder hex=new StringBuilder(64);
            for(byte b:digest){hex.append(Character.forDigit((b>>>4)&15,16));hex.append(Character.forDigit(b&15,16));}
            return hash.contentEquals(hex)?data:null;
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    private static byte[] bounded(Opener source,String name,int limit)throws IOException{
        try(InputStream in=source.open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)return null;
            byte[] buffer=new byte[Math.min(8192,limit)];int n;
            while((n=in.read(buffer))!=-1){
                if(n==0||n>limit-out.size())return null;
                out.write(buffer,0,n);
            }
            return out.size()==0?null:out.toByteArray();
        }
    }
}
