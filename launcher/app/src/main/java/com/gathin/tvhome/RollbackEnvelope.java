package com.gathin.tvhome;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** Private snapshot integrity envelope. SHA-256 detects corruption, not malicious authorship. */
final class RollbackEnvelope {
    static final int MAX_PAYLOAD=16384;
    private static final byte[] MAGIC="MYTV-ROLLBACK-1\n".getBytes(StandardCharsets.US_ASCII);
    private static final int HEADER=MAGIC.length+32;
    private RollbackEnvelope(){}
    static byte[] seal(byte[] payload)throws IOException{
        if(payload==null||payload.length==0||payload.length>MAX_PAYLOAD)throw new IOException("Invalid snapshot length");
        byte[] packet=new byte[HEADER+payload.length];
        System.arraycopy(MAGIC,0,packet,0,MAGIC.length);
        System.arraycopy(digest(payload),0,packet,MAGIC.length,32);
        System.arraycopy(payload,0,packet,HEADER,payload.length);
        return packet;
    }
    static byte[] open(InputStream input)throws IOException{
        if(input==null)throw new IOException("Missing snapshot");
        byte[] packet;
        try(InputStream source=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[1024];int n;
            while((n=source.read(buffer))!=-1){
                if(n==0||n>HEADER+MAX_PAYLOAD-out.size())throw new IOException("Invalid snapshot length");
                out.write(buffer,0,n);
            }
            packet=out.toByteArray();
        }
        if(packet.length<=HEADER)throw new IOException("Truncated snapshot");
        for(int i=0;i<MAGIC.length;i++)if(packet[i]!=MAGIC[i])throw new IOException("Unknown snapshot format");
        byte[] expected=Arrays.copyOfRange(packet,MAGIC.length,HEADER);
        byte[] payload=Arrays.copyOfRange(packet,HEADER,packet.length);
        if(!MessageDigest.isEqual(expected,digest(payload)))throw new IOException("Snapshot integrity failure");
        return payload;
    }
    private static byte[] digest(byte[] data)throws IOException{
        try{return MessageDigest.getInstance("SHA-256").digest(data);}
        catch(NoSuchAlgorithmException impossible){throw new IOException("SHA-256 unavailable",impossible);}
    }
}
