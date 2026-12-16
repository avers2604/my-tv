package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.RadialGradient;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import java.util.Random;

/** Bounded gradient-based atmosphere; no offscreen buffers or bitmap allocation in draw. */
final class WaterAtmosphere {
    static final float HORIZON=.73f;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix=new Matrix();
    private final boolean weak;
    private boolean reducedDetail;
    private final PeriodicNoise noise;
    private final Shader light=new RadialGradient(0,0,1,
        new int[]{0xbfffe5ab,0x55ffd9a1,0x00ffd9a1},new float[]{0,.35f,1},Shader.TileMode.CLAMP);
    private final Shader whiteCloud=new RadialGradient(0,0,1,
        new int[]{0xa7e3edf5,0x60c6d6e0,0x00aebdca},new float[]{0,.48f,1},Shader.TileMode.CLAMP);
    private final Shader darkCloud=new RadialGradient(0,0,1,
        new int[]{0x9b344b62,0x542c3f56,0x002c3f56},null,Shader.TileMode.CLAMP);
    private final Shader fogBank=new RadialGradient(0,0,1,
        new int[]{0x80b5cbd6,0x459cb7c7,0x009cb7c7},new float[]{0,.38f,1},Shader.TileMode.CLAMP);
    private final Shader cloudRim=new RadialGradient(0,0,1,
        new int[]{0x95f6fbff,0x36e9f1f8,0x00e9f1f8},new float[]{0,.45f,1},Shader.TileMode.CLAMP);
    private final Shader sunRay=new RadialGradient(0,0,1,
        new int[]{0x32ffe1a0,0x0cffe1a0,0x00ffe1a0},new float[]{0,.35f,1},Shader.TileMode.CLAMP);
    private final Shader haze=new LinearGradient(0,.35f,0,.8f,
        new int[]{0x0096b2bf,0x5896b2bf,0x0096b2bf},null,Shader.TileMode.CLAMP);
    private final Shader waterFade=new LinearGradient(0,HORIZON,0,1,
        new int[]{0x00415d70,0xb9415d70,0xff293f52},null,Shader.TileMode.CLAMP);
    private final float[] xs,ys,sizes;
    WaterAtmosphere(boolean weak){
        this.weak=weak;
        noise=weak?null:new PeriodicNoise(928);
        int n=AtmospherePolicy.ripples(weak);
        xs=new float[n];ys=new float[n];sizes=new float[n];
        Random rng=new Random(928);
        for(int i=0;i<n;i++){xs[i]=rng.nextFloat();ys[i]=rng.nextFloat();sizes[i]=.6f+rng.nextFloat()*.8f;}
    }
    void setReducedDetail(boolean reduced){reducedDetail=reduced;}
    private int detailCount(int count){return reducedDetail&&!weak?Math.max(1,count/2):count;}
    private void radial(Canvas c,Shader shader,float x,float y,float rx,float ry,int alpha){
        if(alpha<=0)return;
        matrix.reset();matrix.setScale(rx,ry);matrix.postTranslate(x,y);
        shader.setLocalMatrix(matrix);p.setShader(shader);p.setAlpha(alpha);
        c.drawRect(x-rx,y-ry,x+rx,y+ry,p);p.setShader(null);
    }
    void sun(Canvas c,float cloud,float fog,float night,float aspect){
        float strength=AtmospherePolicy.sunlight(cloud,fog,night);
        if(strength<=0)return;
        // Artistic fixed light position, not calculated astronomical coordinates.
        radial(c,light,.76f,.20f,.22f,.22f*aspect,Math.round(155*strength));
        if(!weak&&!reducedDetail){
            for(int i=0;i<3;i++){
                float xx=.64f+i*.095f,yy=.37f+i*.035f;
                radial(c,sunRay,xx,yy,.045f+i*.018f,.26f,Math.round(100*strength));
            }
        }
        p.setColor(0xffffe8be);p.setAlpha(Math.round(230*strength));
        c.drawOval(.739f,.20f-.021f*aspect,.781f,.20f+.021f*aspect,p);
    }
    void cloud(Canvas c,float x,float y,float cloud,float night,float phase,int index){
        int count=AtmospherePolicy.cloudPuffs(weak||reducedDetail);
        for(int i=0;i<count;i++){
            float xx=x+(i-1)*.075f,yy=y+(i%2)*.025f;
            float radius=i==1?.17f:.12f,vertical=.085f,density=1f;
            if(noise!=null){
                float drift=noise.sample(phase,2+index%3,index*.17+i*.21);
                float shape=noise.sample(phase,3,index*.31+i*.13);
                xx+=.024f*drift;yy+=.012f*shape;
                radius*=1f+.12f*shape;vertical*=1f+.14f*drift;
                density=.92f+.08f*shape;
            }
            radial(c,whiteCloud,xx,yy,radius,vertical,Math.round(180*cloud*(1-night)*density));
            radial(c,darkCloud,xx,yy,radius,vertical,Math.round(175*cloud*night*density));
            if(!weak&&!reducedDetail){
                radial(c,darkCloud,xx,yy+vertical*.26f,radius*.92f,vertical*.67f,
                    Math.round(88*cloud*(1-night)*density));
                radial(c,cloudRim,xx-radius*.12f,yy-vertical*.32f,radius*.72f,vertical*.63f,
                    Math.round(145*cloud*(1-night)*density));
            }
        }
    }
    void waterBase(Canvas c,float night){
        p.setColor(LandscapeLayers.mix(0xff517e94,0xff132b40,night));
        c.drawRect(0,HORIZON,1,1,p);
    }
    void waterSurface(Canvas c,float phase,float night,float fog,float cloud,float wind,float rain){
        float rough=AtmospherePolicy.roughness(wind,rain);
        p.setColor(LandscapeLayers.mix(0xff476f86,0xff132b40,night));
        p.setAlpha(AtmospherePolicy.reflectionAlpha(rough,fog));
        c.drawRect(0,HORIZON,1,1,p);
        p.setShader(waterFade);p.setAlpha(Math.round(155*(1-night*.55f)));
        c.drawRect(0,HORIZON,1,1,p);p.setShader(null);
        float sun=AtmospherePolicy.sunlight(cloud,fog,night);
        for(int i=0;i<detailCount(xs.length);i++){
            float depth=ys[i]*ys[i],y=HORIZON+.012f+depth*.248f;
            float x=xs[i]+.028f*AtmospherePolicy.wave(phase,9+i%7,xs[i]*8);
            float length=(.018f+depth*.12f)*sizes[i];
            float height=.0007f+depth*.002f+rough*.0014f;
            float gleam=.5f+.5f*AtmospherePolicy.wave(phase,13+i%5,ys[i]*12);
            if(noise!=null){
                float gust=noise.sample(phase,9+i%7,xs[i]+ys[i]*.37);
                x+=.018f*rough*gust;
                length*=1f+.18f*gust;
                gleam=AtmospherePolicy.unit(gleam*.78f+.22f*(.5f+.5f*gust));
            }
            float sunlight=PhotoWaterMotion.reflectionWeight(sun,rough,fog)
                *Math.max(0,1-Math.abs(x-.76f)/(.09f+depth*.20f));
            p.setColor(LandscapeLayers.mix(0xffc1d9e2,0xff536c83,night));
            p.setAlpha(Math.round((25+45*gleam+60*sunlight)*(1-fog*.55f)));
            c.drawOval(x-length*.5f,y,x+length*.5f,y+height,p);
            if(!weak&&!reducedDetail&&rain>0&&i%3==0){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.00065f);
                p.setAlpha(Math.round(65*rain*(1-gleam)));
                float r=.012f*gleam*(.35f+depth);
                c.drawOval(x-r,y-r*.25f,x+r,y+r*.25f,p);p.setStyle(Paint.Style.FILL);
            }
        }
    }
    void photoGlints(Canvas c,PhotoWaterMotion.Profile profile,float phase,float cloud,float fog,float night,float wind,float rain,boolean registeredV2){
        float light=AtmospherePolicy.sunlight(cloud,fog,night);
        if(light<=0)return;
        float rough=AtmospherePolicy.roughness(wind,rain);
        p.setColor(0xffe6edf0);
        for(int i=0;i<detailCount(xs.length);i++){
            float x=profile==PhotoWaterMotion.Profile.COAST?.48f+xs[i]*.32f:
                profile==PhotoWaterMotion.Profile.CITY?.12f+xs[i]*.76f:.32f+xs[i]*.62f;
            float y=profile==PhotoWaterMotion.Profile.COAST?.54f+ys[i]*.14f:
                profile==PhotoWaterMotion.Profile.CITY?.66f+ys[i]*.31f:.60f+ys[i]*.37f;
            x+=.012f*AtmospherePolicy.wave(phase,9+i%7,xs[i]*8);
            float w=(.008f+.023f*ys[i])*sizes[i],h=.0007f+.0014f*rough;
            float weight=PhotoWaterMotion.glintWeight(profile,x,y,w,h,registeredV2);
            if(weight<=0)continue;
            float gleam=.5f+.5f*AtmospherePolicy.wave(phase,13+i%5,ys[i]*12);
            p.setAlpha(Math.round(75*weight*PhotoWaterMotion.reflectionWeight(light,rough,fog)*gleam*gleam));
            c.drawOval(x-w,y-h,x+w,y+h,p);
        }
    }
    void photoWaterDetails(Canvas c,PhotoWaterMotion.Profile profile,float phase,float rain,float wind,float night,boolean registeredV2){
        photoWaterDetails(c,profile,phase,rain,wind,night,registeredV2,weak||reducedDetail?8:24);
    }
    void photoWaterDetails(Canvas c,PhotoWaterMotion.Profile profile,float phase,float rain,float wind,float night,boolean registeredV2,int budget){
        if(budget<=0)return;
        float wet=PhotoNatureMotion.unit(rain),dark=PhotoNatureMotion.unit(night);
        boolean coast=profile==PhotoWaterMotion.Profile.COAST;
        if(!coast&&wet<=0)return;
        float rough=AtmospherePolicy.roughness(wind,rain);
        int n=Math.min(weak?8:24,budget);
        p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<Math.min(n,xs.length);i++){
            float x=coast?.48f+xs[i]*.32f:
                profile==PhotoWaterMotion.Profile.CITY?.12f+xs[i]*.76f:.32f+xs[i]*.62f;
            float y=coast?.54f+ys[i]*.14f:
                profile==PhotoWaterMotion.Profile.CITY?.66f+ys[i]*.31f:.60f+ys[i]*.37f;
            if(coast){
                float pulse=PhotoNatureMotion.foamPulse(phase,i);
                float w=.007f+.015f*sizes[i],h=.0015f+.002f*pulse;
                x+=.004f*AtmospherePolicy.wave(phase,19+i%5,xs[i]*8);
                float weight=PhotoWaterMotion.glintWeight(profile,x,y,w+.001f,h+.001f,registeredV2);
                if(weight>0){
                    p.setColor(0xffe7eff0);p.setAlpha(Math.round(100*weight*pulse*(.35f+.65f*rough)*(1-.65f*dark)));
                    p.setStrokeWidth(.0007f+.0005f*pulse);
                    c.drawArc(x-w,y-h,x+w,y+h,12,155,false,p);
                }
            }
            if(wet>0&&i%2==0){
                float t=IndoorScenePolicy.progress(phase,34+i%7,ys[i]);
                float w=.003f+.014f*t,h=w*.25f;
                float weight=PhotoWaterMotion.glintWeight(profile,x,y,w+.001f,h+.001f,registeredV2);
                p.setColor(0xffc7dae3);p.setAlpha(Math.round(105*wet*weight*PhotoNatureMotion.leafFade(t)*(1-.6f*dark)));
                p.setStrokeWidth(.0006f);
                c.drawOval(x-w,y-h,x+w,y+h,p);
            }
        }
        p.setStyle(Paint.Style.FILL);p.setAlpha(255);
    }
    float fogOffset(float phase,int index){
        return noise==null?0f:.035f*noise.sample(phase,2+index%3,index*.19);
    }
    void fog(Canvas c,float fog,float night,float phase){
        if(fog<=0)return;
        float density=noise==null?1f:.94f+.06f*noise.sample(phase,2,.61);
        p.setShader(haze);p.setAlpha(Math.round(190*fog*(1-night*.4f)*density));
        c.drawRect(0,.35f,1,.8f,p);p.setShader(null);
        // Wide, overlapping soft banks at different depths. The image itself does not move.
        int layers=weak||reducedDetail?2:4;
        for(int i=0;i<layers;i++){
            float drift=AtmospherePolicy.wave(phase,1+i%3,i*1.7f);
            float xx=.18f+i*.64f/Math.max(1,layers-1)+.14f*drift;
            float yy=.39f+i*.085f;
            radial(c,fogBank,xx,yy,.48f+.08f*i,.095f+.012f*i,
                AmbientLightMotion.fogAlpha(phase,i,fog,night));
        }
    }
}
