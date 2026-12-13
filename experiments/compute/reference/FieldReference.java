import java.util.Arrays;

/** Java host reference for the same integer contract, not the existing Android FastNoiseLite. */
public final class FieldReference {
    private static final int Q=256;
    private static int grid(int w,int h){
        if(w<2||h<2||w>256||h>256)throw new IllegalArgumentException("dimensions");
        return w*h;
    }
    private static int lattice(int seed,int x,int y){
        int v=seed ^ x*0x9e3779b9 ^ y*0x85ebca6b;
        v^=v>>>16;v*=0x7feb352d;v^=v>>>15;v*=0x846ca68b;v^=v>>>16;
        return v&0xffff;
    }
    private static int smooth(int t){return (t*t*(3*Q-2*t)+Q*Q/2)/(Q*Q);}
    private static int lerp(int a,int b,int t){return (a*(Q-t)+b*t+Q/2)/Q;}
    static void field(int seed,int w,int h,int cells,int[] out){
        int n=grid(w,h);
        if(cells<1||cells>16||out.length!=n)throw new IllegalArgumentException("field");
        for(int y=0;y<h;y++){
            int py=y*cells*Q/(h-1),y0=(py/Q)%cells,y1=(y0+1)%cells,ty=smooth(py%Q);
            for(int x=0;x<w;x++){
                int px=x*cells*Q/(w-1),x0=(px/Q)%cells,x1=(x0+1)%cells,tx=smooth(px%Q);
                int a=lerp(lattice(seed,x0,y0),lattice(seed,x1,y0),tx);
                int b=lerp(lattice(seed,x0,y1),lattice(seed,x1,y1),tx);
                out[y*w+x]=lerp(a,b,ty);
            }
        }
    }
    static void mesh(int w,int h,int[] field,int[] v,int[] indices){
        int n=grid(w,h);
        if(field.length!=n||v.length!=n*3||indices.length!=(w-1)*(h-1)*6
            ||field==v||field==indices||v==indices)throw new IllegalArgumentException("mesh");
        for(int z:field)if(z<0||z>65535)throw new IllegalArgumentException("sample");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int i=y*w+x;
            v[3*i]=x*65535/(w-1);v[3*i+1]=y*65535/(h-1);v[3*i+2]=field[i];
        }
        for(int y=0;y<h-1;y++)for(int x=0;x<w-1;x++){
            int a=y*w+x,b=a+1,c=a+w,d=c+1,i=(y*(w-1)+x)*6;
            indices[i]=a;indices[i+1]=b;indices[i+2]=c;indices[i+3]=b;indices[i+4]=d;indices[i+5]=c;
        }
    }
    static void fixtures(){
        int[] f=new int[117],g=new int[117];
        field(42,13,9,4,f);field(42,13,9,4,g);
        if(!Arrays.equals(f,g))throw new AssertionError("determinism");
        for(int y=0;y<9;y++)if(f[y*13]!=f[y*13+12])throw new AssertionError("edge");
        for(int x=0;x<13;x++)if(f[x]!=f[104+x])throw new AssertionError("edge");
        int[] v=new int[12],i=new int[6];
        mesh(2,2,new int[]{1,2,3,4},v,i);
        if(!Arrays.equals(v,new int[]{0,0,1,65535,0,2,0,65535,3,65535,65535,4})
            ||!Arrays.equals(i,new int[]{0,1,2,1,3,2}))throw new AssertionError("mesh");
        int[] bad={7,7,7,7};
        try{field(1,2,2,17,bad);throw new AssertionError("bad cells");}
        catch(IllegalArgumentException expected){}
        if(!Arrays.equals(bad,new int[]{7,7,7,7}))throw new AssertionError("mutated invalid");
    }
}
