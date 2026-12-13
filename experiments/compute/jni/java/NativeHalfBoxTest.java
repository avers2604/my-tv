import java.nio.ByteBuffer;
import java.util.Arrays;

public final class NativeHalfBoxTest {
    private static void check(boolean value,String what){if(!value)throw new AssertionError(what);}
    private static void parity(boolean expectedNative,int w,int h){
        byte[] source=new byte[w*h*4],expected=new byte[((w+1)/2)*((h+1)/2)*4],actual=expected.clone();
        int s=0x5eed1234;
        for(int p=0;p<source.length;p+=4){
            s=s*1664525+1013904223;int a=s>>>24;
            for(int j=0;j<3;j++){s=s*1664525+1013904223;source[p+j]=(byte)((s>>>24)*a/255);}
            source[p+3]=(byte)a;
        }
        HalfBoxReference.resize(source,w,h,expected);
        NativeHalfBox.Session session=new NativeHalfBox.Session(w,h,true);
        for(int i=0;i<3;i++){
            check(session.resize(source,actual)==expectedNative,"backend");
            check(Arrays.equals(expected,actual),"output parity");
        }
        Arrays.fill(actual,(byte)7);
        try{session.resize(new byte[1],actual);throw new AssertionError("invalid input accepted");}
        catch(IllegalArgumentException expectedError){}
        for(byte v:actual)check(v==7,"changed invalid output");
    }
    private static void boundary(){
        ByteBuffer in=ByteBuffer.allocateDirect(16),out=ByteBuffer.allocateDirect(4);
        out.putInt(0,7);
        check(NativeHalfBox.resizeNative(in,2,2,out)==0,"native valid");
        out.putInt(0,7);
        check(NativeHalfBox.resizeNative(ByteBuffer.allocate(16),2,2,out)!=0,"heap buffer");
        check(NativeHalfBox.resizeNative(in,2,3,out)!=0,"length");
        check(NativeHalfBox.resizeNative(in,2,2,out.asReadOnlyBuffer())!=0,"read-only");
        ByteBuffer alias=in.duplicate();alias.position(4);alias.limit(8);
        check(NativeHalfBox.resizeNative(in,2,2,alias.slice())!=0,"overlap");
        check(out.getInt(0)==7,"invalid call changed output");
    }
    private static double median(long[] times){Arrays.sort(times);return times[times.length/2]/1e6;}
    private static void timing(int w,int h){
        byte[] source=new byte[w*h*4],j=new byte[((w+1)/2)*((h+1)/2)*4],r=j.clone();
        Arrays.fill(source,(byte)127);
        NativeHalfBox.Session session=new NativeHalfBox.Session(w,h,true);
        long[] jt=new long[11],rt=new long[11];
        for(int i=-12;i<11;i++){
            long a=System.nanoTime();HalfBoxReference.resize(source,w,h,j);long b=System.nanoTime();
            check(session.resize(source,r),"native backend");long c=System.nanoTime();
            check(Arrays.equals(j,r),"timing parity");
            if(i>=0){jt[i]=b-a;rt[i]=c-b;}
        }
        double javaMs=median(jt),jni=median(rt);
        System.out.printf(java.util.Locale.ROOT,"JNI host %dx%d java=%.3f ms JNI including copies=%.3f ms%n",w,h,javaMs,jni);
    }
    public static void main(String[] args){
        boolean nativeExpected=args.length==1&&args[0].equals("native");
        check(NativeHalfBox.available()==nativeExpected,"library load");
        parity(nativeExpected,1,1);parity(nativeExpected,3,5);parity(nativeExpected,1280,720);
        if(nativeExpected){boundary();timing(1280,720);timing(1920,1080);timing(3840,2160);}
        System.out.println("JNI "+(nativeExpected?"native":"fallback")+" fixtures passed");
    }
}
