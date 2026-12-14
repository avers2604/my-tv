package com.gathin.tvhome;

/** Uses the actual Android pure-Java pixel kernel, not a second reimplementation. */
public final class PhotoSeasonParity {
    public static void main(String[] args) {
        String[] scenes={"lake","city","coast","window"};
        int[][] sizes={{1,1},{67,43},{160,90},{320,180},{960,540}};
        for(int s=0;s<scenes.length;s++)for(int season=0;season<=4;season++)for(int[] size:sizes){
            int w=size[0],h=size[1],seed=0x9e3779b9^(s*17+season*73+w*5+h);
            long hash=0xcbf29ce484222325L;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                seed=seed*1664525+1013904223;int pixel=seed;
                seed=seed*1664525+1013904223;int mask=seed;
                if((x+y)%11==0)mask&=0x00ffffff;
                int out=PhotoSeasonPixels.apply(scenes[s],season,pixel,mask,(x+.5f)/w,(y+.5f)/h);
                hash=(hash^Integer.toUnsignedLong(out))*0x100000001b3L;
            }
            System.out.printf("%d,%d,%dx%d,%016x%n",s,season,w,h,hash);
        }
    }
}
