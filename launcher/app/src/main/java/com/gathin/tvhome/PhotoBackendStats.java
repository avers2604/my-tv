package com.gathin.tvhome;

/** Worker-local counters for completed preparation loops, not frame presentation. */
final class PhotoBackendStats {
    enum Kind { AUTHORED, PROCEDURAL, SKY }
    private final long[][] counts=new long[3][4];
    private long recoveries;
    void record(Kind kind,int units,int nativeUnits,boolean requested){
        if(kind==null||units<1||units>(kind==Kind.SKY?8:113)||nativeUnits<0||nativeUnits>units
                ||(!requested&&nativeUnits!=0)||(kind==Kind.AUTHORED&&(requested||nativeUnits!=0)))return;
        long[] c=counts[kind.ordinal()];
        c[0]++;c[1]+=units;c[2]+=nativeUnits;if(requested)c[3]++;
    }
    void recovery(){recoveries++;}
    String summary(){
        StringBuilder s=new StringBuilder();
        append(s,"authored",counts[0]);append(s,"procedural",counts[1]);append(s,"sky",counts[2]);
        return s.append(" gradeRecovery=").append(recoveries).toString();
    }
    private static void append(StringBuilder s,String name,long[] c){
        s.append(' ').append(name).append('=').append(c[0]).append('/').append(c[1])
            .append('/').append(c[2]).append('/').append(c[3]);
    }
}
