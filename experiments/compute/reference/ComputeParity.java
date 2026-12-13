public final class ComputeParity {
    private static int state=0x5eed1234;
    private static int next(){state=state*1664525+1013904223;return state;}
    private static int mod(int bound){return Integer.remainderUnsigned(next(),bound);}
    private static void line(String label,int[] data){
        StringBuilder out=new StringBuilder(label);
        for(int x:data)out.append(' ').append(x);
        System.out.println(out);
    }
    public static void main(String[] args){
        FieldReference.fixtures();
        for(int k=0;k<32;k++){
            int w=1+mod(31),h=1+mod(29);
            byte[] pixels=new byte[w*h*4];
            for(int i=0;i<pixels.length;i+=4){
                int a=next()>>>24;
                for(int c=0;c<3;c++)pixels[i+c]=(byte)((next()>>>24)*a/255);
                pixels[i+3]=(byte)a;
            }
            byte[] out=new byte[((w+1)/2)*((h+1)/2)*4];
            HalfBoxReference.resize(pixels,w,h,out);
            int[] values=new int[out.length];
            for(int i=0;i<out.length;i++)values[i]=out[i]&255;
            line("rgba "+k+" "+w+" "+h,values);
        }
        for(int k=0;k<24;k++){
            int seed=next(),w=2+mod(17),h=2+mod(19),cells=1+mod(16);
            int[] f=new int[w*h],v=new int[w*h*3],indices=new int[(w-1)*(h-1)*6];
            FieldReference.field(seed,w,h,cells,f);
            FieldReference.mesh(w,h,f,v,indices);
            line("field "+k+" "+w+" "+h+" "+cells,f);
            line("vertices",v);line("indices",indices);
        }
    }
}
