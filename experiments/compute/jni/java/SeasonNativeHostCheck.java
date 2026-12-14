package com.gathin.tvhome;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Random;

/** Host JNI test uses the exact Android Java Session, not a second wrapper. */
public final class SeasonNativeHostCheck {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        boolean nativeExpected=args.length==1&&"native".equals(args[0]);
        long total=0;
        for(String scene:new String[]{"lake","city","coast","window"})for(int season=1;season<=4;season++){
            int[][] sizes="window".equals(scene)&&season==4?new int[][]{{67,43},{320,180},{1600,900}}:
                new int[][]{{67,43},{320,180}};
            for(int[] size:sizes){
                int w=size[0],h=size[1];
                SeasonNative.Session session=new SeasonNative.Session(scene,season,w,h,true);
                int[] p=new int[session.capacity()],m=new int[p.length],expected=new int[p.length];
                Random rng=new Random(w*17L+h+season);
                for(int start=0;start<h;start+=SeasonNative.BAND){
                    int rows=Math.min(SeasonNative.BAND,h-start),count=w*rows;
                    for(int i=0;i<p.length;i++){
                        p[i]=rng.nextInt();m[i]=rng.nextInt();
                        expected[i]=i<count?PhotoSeasonPixels.apply(scene,season,p[i],m[i],
                            (i%w+.5f)/w,(start+i/w+.5f)/h):p[i];
                    }
                    check(session.grade(p,m,start,rows)==nativeExpected);
                    check(Arrays.equals(p,expected));total+=count;
                }
            }
        }
        if(nativeExpected){
            ByteBuffer a=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder());
            ByteBuffer b=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder());
            for(int i=0;i<16;i++){a.putInt(i*4,0xff336633);b.putInt(i*4,0xffff0000);}
            check(SeasonNative.gradeNative(a,a,3,1,4,4,0,4)!=0);
            check(SeasonNative.gradeNative(a.asReadOnlyBuffer(),b,3,1,4,4,0,4)!=0);
            check(SeasonNative.gradeNative(ByteBuffer.allocate(64),b,3,1,4,4,0,4)!=0);
            check(SeasonNative.gradeNative(a,b,3,1,4,4,1,4)!=0);
            check(SeasonNative.gradeNative(a,b,3,1,4,4,0,5)!=0);
            check(SeasonNative.gradeNative(a,b,3,1,4,4,0,4)==0);
            for(int i=0;i<16;i++)check(a.getInt(i*4)==0xff3f812b);
        }
        System.out.println("Season bands: "+total+" matching pixels; native="+nativeExpected);
    }
}
