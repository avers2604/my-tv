/** Same input buffers, warmup, sample count and output digest as Rust.
 * JVM reference only, no Android/ART/JNI or platform BitmapFactory measurement.
 */
public final class ComputeTiming {
    private static final int WARMUP=12,SAMPLES=11;
    private static volatile int sink;
    private static int hash(int h,int value){return (h^value)*0x01000193;}
    private static int digest(byte[] values){
        int h=0x811c9dc5;
        for(byte v:values)h=hash(h,v&255);
        return h;
    }
    private static int digest(int[] f,int[] v,int[] i){
        int h=0x811c9dc5;
        for(int x:f)h=hash(h,x);
        for(int x:v)h=hash(h,x);
        for(int x:i)h=hash(h,x);
        return h;
    }
    private static void report(String name,int i,long ns,int checksum){
        sink=checksum;
        if(i>=0)System.out.println(name+","+i+","+ns+","+Integer.toUnsignedString(checksum));
    }
    private static void rgba(int w,int h){
        byte[] in=new byte[w*h*4],out=new byte[((w+1)/2)*((h+1)/2)*4];
        int s=0x5eed1234;
        for(int p=0;p<in.length;p+=4){
            s=s*1664525+1013904223;
            int a=s>>>24;
            for(int j=0;j<3;j++){
                s=s*1664525+1013904223;in[p+j]=(byte)((s>>>24)*a/255);
            }
            in[p+3]=(byte)a;
        }
        String name="rgba_"+w+"x"+h;
        for(int i=-WARMUP;i<SAMPLES;i++){
            long start=System.nanoTime();
            HalfBoxReference.resize(in,w,h,out);
            long ns=System.nanoTime()-start;
            report(name,i,ns,digest(out));
        }
    }
    private static void grid(int w,int h){
        int[] f=new int[w*h],v=new int[w*h*3],indices=new int[(w-1)*(h-1)*6];
        String name="field_mesh_"+w+"x"+h;
        for(int i=-WARMUP;i<SAMPLES;i++){
            long start=System.nanoTime();
            FieldReference.field(42,w,h,8,f);
            FieldReference.mesh(w,h,f,v,indices);
            long ns=System.nanoTime()-start;
            report(name,i,ns,digest(f,v,indices));
        }
    }
    public static void main(String[] args){
        System.out.println("case,sample,ns,checksum");
        rgba(1280,720);rgba(1920,1080);rgba(3840,2160);
        grid(128,128);grid(256,256);
    }
}
