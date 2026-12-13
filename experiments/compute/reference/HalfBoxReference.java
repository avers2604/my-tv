import java.util.Arrays;

/** Host-only Java reference; same contract as the Rust experiment, not Android Bitmap decoding. */
public final class HalfBoxReference {
    static void resize(byte[] input,int width,int height,byte[] output){
        if(width<=0||height<=0||width>8192||height>8192||(long)width*height>8_400_000)
            throw new IllegalArgumentException("dimensions");
        int w=(width+1)/2,h=(height+1)/2;
        if(input.length!=width*height*4||output.length!=w*h*4||input==output)
            throw new IllegalArgumentException("buffer");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int x0=x*2,y0=y*2,x1=Math.min(x0+2,width),y1=Math.min(y0+2,height);
            int n=(x1-x0)*(y1-y0);
            for(int k=0;k<4;k++){
                int sum=0;
                for(int sy=y0;sy<y1;sy++)for(int sx=x0;sx<x1;sx++)
                    sum+=input[(sy*width+sx)*4+k]&255;
                output[(y*w+x)*4+k]=(byte)((sum+n/2)/n);
            }
        }
    }
    static byte[] bytes(int... values){
        byte[] result=new byte[values.length];
        for(int i=0;i<values.length;i++)result[i]=(byte)values[i];
        return result;
    }
    static void equal(byte[] actual,byte[] expected){
        if(!Arrays.equals(actual,expected))throw new AssertionError(Arrays.toString(actual));
    }
    public static void main(String[] args){
        byte[] out=new byte[4];
        resize(bytes(0,0,0,0,40,20,10,40,100,60,30,100,200,100,50,200),2,2,out);
        equal(out,bytes(85,45,23,85));
        out=new byte[16];
        resize(bytes(1,1,1,255,2,2,2,255,9,9,9,255,3,3,3,255,4,4,4,255,7,7,7,255,
                     10,10,10,255,20,20,20,255,30,30,30,255),3,3,out);
        equal(out,bytes(3,3,3,255,8,8,8,255,15,15,15,255,30,30,30,255));
        out=bytes(7,7,7,7);
        try{resize(new byte[3],1,1,out);throw new AssertionError("invalid input accepted");}
        catch(IllegalArgumentException expected){}
        equal(out,bytes(7,7,7,7));
        resize(bytes(10,20,30,40),1,1,out);
        equal(out,bytes(10,20,30,40));
        System.out.println("Java reference fixtures passed");
    }
}
