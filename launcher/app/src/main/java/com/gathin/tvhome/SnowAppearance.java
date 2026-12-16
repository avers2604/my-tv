package com.gathin.tvhome;

/** Three depth bands with continuous density and edge fade; reusable output rx, ry, alpha. */
final class SnowAppearance {
    private SnowAppearance(){}
    private static float unit(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float smooth(float x){x=unit(x);return x*x*(3-2*x);}
    static void fill(float[] out,int index,int total,float speed,float x,float y,float snow,float aspect,float phase){
        if(out==null||out.length!=3||total<1||total>256||index<0||index>=total)
            throw new IllegalArgumentException("snow appearance buffer");
        int layer=index%3;
        float velocity=Float.isFinite(speed)?Math.max(.5f,Math.min(1.5f,speed)):1;
        aspect=Float.isFinite(aspect)?Math.max(.5f,Math.min(3,aspect)):1;
        float radius=(layer==0?.0012f:layer==1?.0023f:.0038f)*(.75f+.35f*velocity);
        float turn=1;
        if(layer>0){
            // Low-cost periodic flutter, with a different phase per flake.
            double p=(Float.isFinite(phase)?phase%600.0:0)*(layer==1?39:73)/600.0+index*.61803398875;
            float triangle=(float)Math.abs(2*(p-Math.floor(p))-1);
            turn=1-(layer==1?.15f:.30f)*smooth(triangle);
        }
        float strength=unit(snow);
        float density=smooth((1.25f*strength-index/(float)total)/.25f);
        float edge=smooth(Math.min(unit(x),1-unit(x))/.035f)*smooth(Math.min(unit(y),1-unit(y))/.045f);
        out[0]=radius*turn;
        out[1]=radius*aspect*(.9f+.1f*turn);
        out[2]=Math.round((layer==0?108:layer==1?170:220)*strength*density*edge);
    }
}
