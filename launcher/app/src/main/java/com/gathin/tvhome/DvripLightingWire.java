package com.gathin.tvhome;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.MessageDigest;

/** Small, single-use DVRIP-Web subset. Only login and named lighting reads can be sent. */
final class DvripLightingWire {
    static final int LOGIN=1000,LOGIN_REPLY=1001,READ=1042,READ_REPLY=1043,MAX=32768;
    enum Section {
        PARAMETERS("Camera.Param"),EXTENDED("Camera.ParamEx");
        final String key;Section(String key){this.key=key;}
    }
    static String sofia(String password)throws Exception{
        byte[] digest=MessageDigest.getInstance("MD5").digest(password.getBytes(StandardCharsets.UTF_8));
        String alphabet="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        StringBuilder out=new StringBuilder(8);
        for(int i=0;i<digest.length;i+=2)out.append(alphabet.charAt(((digest[i]&255)+(digest[i+1]&255))%62));
        return out.toString();
    }
    static byte[] encode(int session,int sequence,int id,String json)throws IOException{
        if(!((id==LOGIN&&session==0&&sequence==0)||(id==READ&&session!=0&&sequence>=1&&sequence<=2)))
            throw new IOException("DVRIP request denied");
        byte[] bytes=json.getBytes(StandardCharsets.UTF_8);
        if(bytes.length<2||bytes.length>MAX-2)throw new IOException("DVRIP length");
        ByteBuffer b=ByteBuffer.allocate(20+bytes.length+2).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte)255).put((byte)1).putShort((short)0).putInt(session).putInt(sequence)
            .putShort((short)0).putShort((short)id).putInt(bytes.length+2).put(bytes).put((byte)10).put((byte)0);
        return b.array();
    }
    static final class Frame {
        final int session,sequence,id;final String json;
        Frame(int session,int sequence,int id,String json){this.session=session;this.sequence=sequence;this.id=id;this.json=json;}
    }
    static Frame read(InputStream raw,int expectedId,int sequence)throws IOException{
        DataInputStream in=new DataInputStream(raw);
        byte[] header=new byte[20];in.readFully(header);
        ByteBuffer b=ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        int magic=b.get()&255,type=b.get()&255;short reserved=b.getShort();
        int sid=b.getInt(),seq=b.getInt();short reserved2=b.getShort();int id=b.getShort()&65535,len=b.getInt();
        if(magic!=255||(type!=0&&type!=1)||reserved!=0||reserved2!=0||id!=expectedId||seq!=sequence||
            (id!=LOGIN_REPLY&&id!=READ_REPLY)||len<3||len>MAX)throw new IOException("DVRIP response header");
        byte[] payload=new byte[len];in.readFully(payload);
        if(payload[len-1]!=0)throw new IOException("DVRIP terminator");
        int end=len-1;if(end>0&&payload[end-1]==10)end--;
        String json=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(payload,0,end)).toString();
        validateJsonBounds(json);return new Frame(sid,seq,id,json);
    }
    /** Preflight depth/structure before Android JSONObject parsing. */
    static void validateJsonBounds(String json)throws IOException{
        if(json==null||json.length()>MAX||!json.trim().startsWith("{")||!json.trim().endsWith("}"))throw new IOException("JSON shape");
        char[] stack=new char[20];int depth=0,containers=0;boolean quoted=false,escaped=false,finished=false;
        for(int i=0;i<json.length();i++){
            char c=json.charAt(i);
            if(quoted){
                if(c<32)throw new IOException("JSON control");
                if(escaped){escaped=false;continue;}
                if(c=='\\'){escaped=true;continue;}
                if(c=='"')quoted=false;
                continue;
            }
            if(finished){if(c!=' '&&c!='\t'&&c!='\r'&&c!='\n')throw new IOException("JSON trailing data");continue;}
            if(c=='"'){quoted=true;continue;}
            if(c=='{'||c=='['){
                if(depth>=stack.length||++containers>512)throw new IOException("JSON nesting");
                stack[depth++]=c;
            }else if(c=='}'||c==']'){
                if(depth==0||stack[--depth]!=(c=='}'?'{':'['))throw new IOException("JSON nesting");
                if(depth==0)finished=true;
            }else if(c=='/'||c=='#'||c=='\''||(c<32&&c!='\t'&&c!='\r'&&c!='\n'))throw new IOException("JSON syntax");
        }
        if(quoted||depth!=0||!finished)throw new IOException("JSON incomplete");
    }
    static int session(String raw)throws IOException{
        if(raw==null||!raw.matches("0[xX][0-9a-fA-F]{1,8}"))throw new IOException("Invalid session");
        long number=Long.parseLong(raw.substring(2),16);if(number==0)throw new IOException("Empty session");
        return (int)number;
    }
}
