package io.github.avers2604.mytv.connect;

import java.io.*;

/** Native Remote v2 varint-length frames. Limit before allocation or protobuf parsing. */
final class NativeRemoteFrame {
    static final int MAX = 65536;
    private NativeRemoteFrame() {}
    static byte[] read(InputStream input) throws IOException {
        int length = 0;
        for (int i=0;i<3;i++) {
            int b=input.read();
            if(b<0){
                if(i==0)return null;
                throw new EOFException("Incomplete frame length");
            }
            length |= (b&127) << (7*i);
            if((b&128)==0){
                if(length<=0||length>MAX||(i>0&&(b&127)==0))throw new IOException("Invalid frame length");
                byte[] result=new byte[length];
                new DataInputStream(input).readFully(result);
                return result;
            }
        }
        throw new IOException("Frame too large");
    }
    static void write(OutputStream output,byte[] payload)throws IOException{
        if(payload==null||payload.length==0||payload.length>MAX)throw new IOException("Invalid frame length");
        int length=payload.length;
        while(length>=128){output.write((length&127)|128);length>>>=7;}
        output.write(length);
        output.write(payload);output.flush();
    }
}
