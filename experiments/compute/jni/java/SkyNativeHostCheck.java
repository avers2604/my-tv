package com.gathin.tvhome;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;
public final class SkyNativeHostCheck {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        boolean nativeExpected=args.length==1&&"native".equals(args[0]);
        long total=0;int maximum=0;
        for(int[] size:new int[][]{{1,1},{67,43},{160,90},{320,180}}){
            int w=size[0],h=size[1];int[] mask=new int[w*h],out=new int[w*h],expected=new int[w*h];
            Random rng=new Random(w*17L+h);
            for(int i=0;i<mask.length;i++)mask[i]=rng.nextInt();
            SkyNative.Session session=new SkyNative.Session(mask,w,h,true);
            for(int frame=0;frame<8;frame++){
                PhotoNatureMotion.fillSkyFrame(mask,expected,w,h,frame);
                check(session.fill(out,frame)==nativeExpected);
                for(int i=0;i<out.length;i++){
                    check((out[i]&0xffffff)==(expected[i]&0xffffff));
                    int delta=Math.abs((out[i]>>>24)-(expected[i]>>>24));
                    check(delta<=(nativeExpected?1:0));maximum=Math.max(maximum,delta);
                }
                total+=out.length;
            }
        }
        if(nativeExpected){
            ByteBuffer a=ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder());
            ByteBuffer b=ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder());
            for(int i=0;i<4;i++){a.putInt(i*4,0xffff0000);b.putInt(i*4,7);}
            check(SkyNative.fillNative(a,a,2,2,0)!=0);
            check(SkyNative.fillNative(a,b.asReadOnlyBuffer(),2,2,0)!=0);
            check(SkyNative.fillNative(ByteBuffer.allocate(16),b,2,2,0)!=0);
            check(SkyNative.fillNative(a,b,2,2,8)!=0);
            check(SkyNative.fillNative(a,b,3,2,0)!=0);
            for(int i=0;i<4;i++)check(b.getInt(i*4)==7);
            check(SkyNative.fillNative(a,b,2,2,0)==0);
        }
        System.out.println("Sky JNI: "+total+" pixels; max alpha delta "+maximum+"; native="+nativeExpected);
    }
}
