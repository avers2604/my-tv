package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Matrix;
import java.util.Random;

/** Atmospheric, space and abstract scenes drawn procedurally. Reuse paths, shaders and arrays. */
final class ArtisticScenes {
    private static final double TAU=2*Math.PI;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ribbon=new Path(),mountains=new Path();
    private final Matrix transform=new Matrix();
    private final int bands,samples;
    private final float[] sx,sy,ss;
    private final Shader auroraSky=new LinearGradient(0,0,0,1,0xff050d22,0xff1a3645,Shader.TileMode.CLAMP);
    private final Shader spaceSky=new LinearGradient(0,0,0,1,0xff030616,0xff15102c,Shader.TileMode.CLAMP);
    private final Shader abstractSky=new LinearGradient(0,0,1,1,0xff0a1028,0xff20294f,Shader.TileMode.CLAMP);
    private final Shader[] auroraColors={
        new LinearGradient(0,.15f,0,.68f,new int[]{0x0013d5a5,0xa52fe9b6,0x0013d5a5},null,Shader.TileMode.CLAMP),
        new LinearGradient(0,.15f,0,.68f,new int[]{0x003080ed,0x806e9cff,0x003080ed},null,Shader.TileMode.CLAMP),
        new LinearGradient(0,.15f,0,.68f,new int[]{0x00b06dff,0x80b06dff,0x00b06dff},null,Shader.TileMode.CLAMP)};
    private final Shader planet=new RadialGradient(-.32f,-.35f,1.4f,
        new int[]{0xffa5c9e8,0xff536eac,0xff14203d},null,Shader.TileMode.CLAMP);
    private final Shader glow=new RadialGradient(0,0,1,new int[]{0x80646dd9,0x003a2770},null,Shader.TileMode.CLAMP);
    private final Shader[] blobs={
        new RadialGradient(0,0,1,new int[]{0x99717cf5,0x00717cf5},null,Shader.TileMode.CLAMP),
        new RadialGradient(0,0,1,new int[]{0x9973c9ce,0x0073c9ce},null,Shader.TileMode.CLAMP),
        new RadialGradient(0,0,1,new int[]{0x997d54b1,0x007d54b1},null,Shader.TileMode.CLAMP)};
    ArtisticScenes(boolean weak){
        bands=ArtisticScenePolicy.ribbons(weak);samples=ArtisticScenePolicy.samples(weak);
        int n=ArtisticScenePolicy.stars(weak);sx=new float[n];sy=new float[n];ss=new float[n];
        Random rng=new Random(519);
        for(int i=0;i<n;i++){sx[i]=rng.nextFloat();sy[i]=rng.nextFloat();ss[i]=.6f+rng.nextFloat();}
        mountains.moveTo(0,1);mountains.lineTo(0,.76f);
        for(int i=0;i<=20;i++)mountains.lineTo(i/20f,.75f-rng.nextFloat()*.16f);
        mountains.lineTo(1,1);mountains.close();
    }
    private void background(Canvas c,Shader shader){
        p.setShader(shader);p.setAlpha(255);c.drawRect(0,0,1,1,p);p.setShader(null);
    }
    private static float wave(float phase,float cycles){return (float)Math.sin(TAU*phase*cycles/ArtisticScenePolicy.PERIOD);}
    private static float oscillate(float phase,float cycles,float offset){return (float)Math.sin(TAU*phase*cycles/ArtisticScenePolicy.PERIOD+offset);}
    private void stars(Canvas c,float phase,float height){
        p.setColor(0xffe6f4ff);
        for(int i=0;i<sx.length;i++){
            // Slow twinkle, deliberately bounded; no strobe.
            p.setAlpha(110+Math.round(45*oscillate(phase,12,sx[i]*17)));
            float r=.0007f*ss[i];
            c.drawOval(sx[i]-r,sy[i]*height-r*1.7f,sx[i]+r,sy[i]*height+r*1.7f,p);
        }
    }
    private float ribbonY(float x,float phase,int i){
        return .25f+i*.032f+.065f*oscillate(phase,4,x*8+i*.55f)
            +.025f*oscillate(phase,7,x*15-i*.8f);
    }
    boolean aurora(Canvas c,float phase,float aspect,GpuAbstractEffect.Backend gpu){
        background(c,auroraSky);stars(c,phase,.78f);
        boolean enhanced=gpu!=null&&gpu.draw(c,phase,aspect);
        if(!enhanced)for(int i=0;i<bands;i++){
            ribbon.rewind();
            for(int j=0;j<=samples;j++){
                float x=j/(float)samples,y=ribbonY(x,phase,i);
                if(j==0)ribbon.moveTo(x,y);else ribbon.lineTo(x,y);
            }
            for(int j=samples;j>=0;j--){
                float x=j/(float)samples,y=ribbonY(x,phase,i)+.08f+.035f*oscillate(phase,3,x*10+i);
                ribbon.lineTo(x,y);
            }
            ribbon.close();p.setShader(auroraColors[i%auroraColors.length]);
            p.setAlpha(105+Math.round(20*oscillate(phase,5,i)));
            c.drawPath(ribbon,p);p.setShader(null);
        }
        p.setColor(0xff0b1c2a);c.drawPath(mountains,p);
        return enhanced;
    }
    private void radial(Canvas c,Shader shader,float x,float y,float rx,float ry,int alpha){
        transform.reset();transform.setScale(rx,ry);transform.postTranslate(x,y);
        shader.setLocalMatrix(transform);
        p.setShader(shader);p.setAlpha(alpha);c.drawRect(x-rx,y-ry,x+rx,y+ry,p);p.setShader(null);
    }
    void space(Canvas c,float phase,float aspect){
        background(c,spaceSky);
        radial(c,glow,.65f,.35f,.48f,.55f,125);stars(c,phase,1);
        float x=.67f+.025f*wave(phase,2),y=.40f+.018f*wave(phase,3);
        float rx=.15f,ry=rx*aspect;
        int saved=c.save();c.translate(x,y);c.scale(rx,ry);
        p.setShader(planet);p.setAlpha(255);c.drawCircle(0,0,1,p);p.setShader(null);
        p.setColor(0x99cad7f6);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.018f);
        c.rotate(-17f);
        // Ring foreground half only; avoid painting a full ring across the planet.
        c.drawArc(-1.45f,-.42f,1.45f,.42f,0,180,false,p);
        p.setStyle(Paint.Style.FILL);c.restoreToCount(saved);
        float angle=(float)(TAU*phase/ArtisticScenePolicy.PERIOD*4);
        float moonX=.30f+.08f*(float)Math.cos(angle),moonY=.27f+.055f*(float)Math.sin(angle);
        p.setColor(0xff97a5bc);c.drawOval(moonX-.025f,moonY-.025f*aspect,moonX+.025f,moonY+.025f*aspect,p);
    }
    void abstractScene(Canvas c,float phase){
        background(c,abstractSky);
        for(int i=0;i<bands;i++){
            float x=.5f+.31f*oscillate(phase,3,i*1.9f);
            float y=.5f+.32f*oscillate(phase,2,i*2.7f);
            radial(c,blobs[i%blobs.length],x,y,.38f,.46f,115);
        }
    }
}
