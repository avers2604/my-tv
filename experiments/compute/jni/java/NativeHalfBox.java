import java.nio.ByteBuffer;

/** Standalone host JNI experiment, not part of Android sources. */
public final class NativeHalfBox {
    private static final class Loader {
        static final boolean AVAILABLE=load();
        private static boolean load(){
            try{System.loadLibrary("mytv_compute_jni");return true;}
            catch(LinkageError|SecurityException e){return false;}
        }
    }
    static boolean available(){return Loader.AVAILABLE;}
    // Package-private only for boundary tests. Call with exclusive, live direct buffers.
    static native int resizeNative(ByteBuffer input,int width,int height,ByteBuffer output);

    public static final class Session {
        private final int width,height,src,dst;
        private ByteBuffer input,output;
        private boolean nativeEnabled;
        public Session(int width,int height,boolean preferNative){
            if(width<=0||height<=0||width>8192||height>8192||(long)width*height>8_400_000)
                throw new IllegalArgumentException("dimensions");
            this.width=width;this.height=height;
            src=width*height*4;dst=((width+1)/2)*((height+1)/2)*4;
            nativeEnabled=preferNative&&available();
        }
        /** Returns true only if native call and output copy succeeded. Caller owns arrays. */
        public synchronized boolean resize(byte[] source,byte[] target){
            if(source==null||target==null||source==target||source.length!=src||target.length!=dst)
                throw new IllegalArgumentException("buffer");
            if(nativeEnabled){
                try{
                    if(input==null){
                        input=ByteBuffer.allocateDirect(src);output=ByteBuffer.allocateDirect(dst);
                    }
                    input.clear();input.put(source);output.clear();
                    if(resizeNative(input,width,height,output)==0){
                        output.get(target);return true;
                    }
                }catch(LinkageError|RuntimeException|OutOfMemoryError failure){
                    // Private staging buffers never expose a partial native result.
                }
                nativeEnabled=false;input=null;output=null;
            }
            HalfBoxReference.resize(source,width,height,target);
            return false;
        }
    }
}
