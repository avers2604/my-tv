package io.github.avers2604.mytv.protocol;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/** Optional catalog extension; existing 128-byte ASCII command frames remain unchanged. */
public final class ConnectCatalog {
    public static final int LIMIT=64;
    private ConnectCatalog(){}
    public static final class Request {
        public final long sequence;
        public final String token;
        public final int index; // -1 lists, nonnegative opens an entry from the connection-local snapshot
        private Request(long sequence,String token,int index){this.sequence=sequence;this.token=token;this.index=index;}
    }
    public static Request request(String frame){
        if(frame==null||frame.length()>ConnectWire.MAX_LINE)return null;
        String[] parts=frame.split(" ",-1);
        boolean list=parts.length==3&&"CAT".equals(parts[0]);
        boolean open=parts.length==4&&"OPEN".equals(parts[0]);
        if((!list&&!open)||!parts[1].matches("[1-9][0-9]{0,18}")||!ConnectWire.token(parts[2]))return null;
        try{
            int index=-1;
            if(open){
                if(!parts[3].matches("0|[1-9][0-9]?"))return null;
                index=Integer.parseInt(parts[3]);
                if(index>=LIMIT)return null;
            }
            return new Request(Long.parseLong(parts[1]),parts[2],index);
        }catch(NumberFormatException invalid){return null;}
    }
    public static boolean validPackage(String pkg){
        return pkg!=null&&pkg.length()<=255&&pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    }
    public static final class Entry {
        public final String pkg,label;
        private Entry(String pkg,String label){this.pkg=pkg;this.label=label;}
        public static Entry of(String pkg,String label){
            if(!validPackage(pkg)||label==null||label.length()>80||label.trim().isEmpty()
                ||label.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}].*")
                ||label.getBytes(StandardCharsets.UTF_8).length>240)return null;
            return new Entry(pkg,label);
        }
    }
    public static void write(OutputStream output,List<Entry> entries)throws IOException{
        if(entries==null||entries.size()>LIMIT)throw new IOException("Catalog too large");
        Set<String> seen=new HashSet<>();
        for(Entry entry:entries)
            if(entry==null||Entry.of(entry.pkg,entry.label)==null||!seen.add(entry.pkg))throw new IOException("Invalid catalog");
        ConnectWire.write(output,"CATALOG");
        DataOutputStream out=new DataOutputStream(output);
        out.writeByte(entries.size());
        for(Entry entry:entries){writeText(out,entry.pkg);writeText(out,entry.label);}
        out.flush();
    }
    private static void writeText(DataOutputStream out,String value)throws IOException{
        byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
        out.writeShort(bytes.length);out.write(bytes);
    }
    /** Call only after receiving the exact CATALOG response line. */
    public static List<Entry> read(InputStream input)throws IOException{
        DataInputStream in=new DataInputStream(input);
        int count=in.readUnsignedByte();
        if(count>LIMIT)throw new IOException("Catalog too large");
        List<Entry> result=new ArrayList<>(count);Set<String> seen=new HashSet<>();
        for(int i=0;i<count;i++){
            Entry entry=Entry.of(readText(in,255),readText(in,240));
            if(entry==null||!seen.add(entry.pkg))throw new IOException("Invalid catalog");
            result.add(entry);
        }
        return Collections.unmodifiableList(result);
    }
    private static String readText(DataInputStream in,int max)throws IOException{
        int size=in.readUnsignedShort();
        if(size<1||size>max)throw new IOException("Invalid field length");
        byte[] bytes=new byte[size];in.readFully(bytes);
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    }
}
