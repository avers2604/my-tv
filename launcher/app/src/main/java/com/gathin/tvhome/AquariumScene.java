package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Matrix;
import java.util.Random;

/** Original layered aquarium. No image, video, audio or offscreen buffers. */
final class AquariumScene {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spritePaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final float[] plantMesh=new float[2*5*9];
    private final float[] spriteMesh=new float[9*5*2];
    private final LightingColorFilter[] fishLights=new LightingColorFilter[8];
    private final Matrix matrix=new Matrix();
    private final Path body=new Path(),tail=new Path(),fin=new Path(),leaf=new Path(),ripple=new Path();
    private final boolean weak;
    private int pressureTier;
    void setPressureTier(int tier){pressureTier=tier;}
    private int optional(int count){return AmbientWorkloadPolicy.optionalCount(count,pressureTier);}
    private final PeriodicNoise noise;
    private final float[] xs,ys,sizes;
    private final float[] fishFrame,bubbleFrame;
    private final int[] photoFishOrder;
    private final Shader water=new LinearGradient(0,0,0,1,
        new int[]{0xff27677b,0xff0c4055,0xff041f2d},null,Shader.TileMode.CLAMP);
    private final Shader light=new RadialGradient(0,0,1,
        new int[]{0x668ee2e5,0x008ee2e5},null,Shader.TileMode.CLAMP);
    private final Shader sand=new LinearGradient(0,.82f,0,1,0xff486b64,0xff172d32,Shader.TileMode.CLAMP);
    private final Shader[] skin={
        new LinearGradient(0,-.55f,0,.55f,new int[]{0xff925c35,0xffedb665,0xfff1d7a2},null,Shader.TileMode.CLAMP),
        new LinearGradient(0,-.55f,0,.55f,new int[]{0xff326e8e,0xff6abfc8,0xffc5e0dc},null,Shader.TileMode.CLAMP),
        new LinearGradient(0,-.55f,0,.55f,new int[]{0xff427e78,0xffa4cbb0,0xffd6e5cb},null,Shader.TileMode.CLAMP)};
    AquariumScene(boolean weak){
        this.weak=weak;
        fishFrame=new float[5*AquariumMotion.fish(weak)];
        photoFishOrder=new int[fishFrame.length/5];
        bubbleFrame=new float[4*(weak?18:48)];
        for(int i=0;i<fishLights.length;i++){
            int red=150+i*15,green=185+i*10,blue=205+i*7;
            fishLights[i]=new LightingColorFilter(0xff000000|(red<<16)|(green<<8)|blue,0);
        }
        noise=weak?null:new PeriodicNoise(7319);
        int n=Math.max(AquariumMotion.caustics(weak),IndoorScenePolicy.drops(weak));
        xs=new float[n];ys=new float[n];sizes=new float[n];
        Random rng=new Random(7319);
        for(int i=0;i<n;i++){xs[i]=rng.nextFloat();ys[i]=rng.nextFloat();sizes[i]=.65f+rng.nextFloat()*.7f;}
        AquariumDepth.order(ys,photoFishOrder.length,photoFishOrder);
    }
    private void rect(Canvas c,Shader shader,float left,float top,float right,float bottom){
        p.setShader(shader);p.setAlpha(255);c.drawRect(left,top,right,bottom,p);p.setShader(null);
    }
    private void light(Canvas c,float phase){
        for(int i=0;i<optional(weak?2:4);i++){
            float x=.12f+i*.25f+.04f*AtmospherePolicy.wave(phase,4,i);
            float width=.22f;int alpha=155;
            if(noise!=null&&pressureTier<3){
                float drift=noise.sample(phase,4,i*.23);
                x+=.026f*drift;width*=1f+.12f*drift;alpha=155+Math.round(20*drift);
            }
            matrix.reset();matrix.setScale(width,.62f);matrix.postTranslate(x,.18f);
            light.setLocalMatrix(matrix);p.setShader(light);p.setAlpha(alpha);
            c.drawRect(x-width,0,x+width,.8f,p);p.setShader(null);
        }
    }
    private void floor(Canvas c,float phase){
        rect(c,sand,0,.82f,1,1);
        caustics(c,phase);
        for(int i=0;i<(weak?5:12);i++){
            float x=xs[i],y=.86f+ys[i]*.11f,r=.015f*sizes[i];
            p.setColor(i%2==0?0xff385451:0xff506a60);
            c.drawOval(x-r,y-r*.6f,x+r,y+r*.6f,p);
        }
    }
    private void caustics(Canvas c,float phase){
        for(int i=0;i<optional(AquariumMotion.caustics(weak));i++){
            float x=xs[i]+.025f*AtmospherePolicy.wave(phase,8+i%4,ys[i]*7);
            float y=.825f+ys[i]*.17f,w=.025f+ys[i]*.06f;
            float arch=.009f;
            int alpha=12+Math.round(65*AmbientLightMotion.caustic(phase,x,.45f));
            if(noise!=null&&pressureTier<3){
                float bend=noise.sample(phase,11+i%5,xs[i]+ys[i]*.53);
                w*=1f+.16f*bend;arch*=1f+.30f*bend;
                alpha=Math.max(16,Math.min(72,alpha+Math.round(8*bend)));
            }
            ripple.rewind();ripple.moveTo(x-w,y);ripple.quadTo(x,y-arch,x+w,y);
            p.setColor(0xffb7e5cd);p.setAlpha(alpha);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.0015f);c.drawPath(ripple,p);p.setStyle(Paint.Style.FILL);
        }
    }
    private void plants(Canvas c,float phase,boolean front){
        int n=weak?4:9;
        for(int i=0;i<n;i++){
            float x=xs[i],h=(front?.20f:.13f)*sizes[i],base=front?.98f:.87f;
            float sway=.03f*AtmospherePolicy.wave(phase,13,x*6);
            for(int j=0;j<(weak?2:4);j++){
                float bend=(j-1.5f)*.018f+sway
                    +.009f*AtmospherePolicy.wave(phase,9+j%3,x*6+j*.7f);
                leaf.rewind();leaf.moveTo(x,base);
                leaf.cubicTo(x-.012f,base-h*.45f,x+bend-.015f,base-h*.8f,x+bend,base-h);
                leaf.cubicTo(x+bend+.012f,base-h*.72f,x+.018f,base-h*.35f,x,base);leaf.close();
                p.setColor(front?0xff25594e:(j%2==0?0xff367d6b:0xff438f78));
                c.drawPath(leaf,p);
            }
        }
    }
    private void fish(Canvas c,float phase,float aspect,int i){
        int k=5*i;
        float xx=fishFrame[k],yy=fishFrame[k+1],facing=fishFrame[k+2];
        float r=.032f*sizes[i]*(.7f+ys[i]*.6f);
        float tall=i%3==1?1.24f:i%3==2?.78f:1f;
        int saved=c.save();c.translate(xx,yy);c.scale(r*facing,r*aspect*tall);
        float beat=fishFrame[k+3];
        tail.rewind();tail.moveTo(-.68f,0);
        tail.quadTo(-1.12f+beat*.4f,-.34f,-1.45f+beat,-.56f);
        tail.lineTo(-1.31f+beat,0);tail.lineTo(-1.45f+beat,.56f);tail.close();
        p.setColor(i%3==0?0xffd6a25f:i%3==1?0xff5a9fac:0xff77a38e);c.drawPath(tail,p);
        body.rewind();body.moveTo(-.84f,0);
        body.cubicTo(-.57f,-.48f,.05f,-.62f,.72f,-.28f);
        body.quadTo(1.05f,-.10f,1,0);
        body.cubicTo(.70f,.42f,-.37f,.55f,-.84f,0);body.close();
        p.setShader(skin[i%skin.length]);p.setAlpha(255);c.drawPath(body,p);p.setShader(null);
        fin.rewind();fin.moveTo(-.52f,-.27f);fin.quadTo(-.12f,-.86f,.22f,-.40f);fin.close();
        p.setColor(0xffa4c8bd);p.setAlpha(115);c.drawPath(fin,p);
        fin.rewind();fin.moveTo(.12f,.10f);
        fin.quadTo(-.28f,.22f+beat*.12f,-.46f,.43f+beat*.25f);
        fin.quadTo(.06f,.47f,.12f,.10f);fin.close();c.drawPath(fin,p);
        if(!weak){
            int clipped=c.save();c.clipPath(body);
            p.setColor(i%3==0?0xff885937:0xff315c68);p.setAlpha(85);
            for(int j=0;j<3;j++){
                float x=-.49f+j*.30f;c.drawOval(x,-.48f,x+.11f,.48f,p);
            }
            c.restoreToCount(clipped);
        }
        p.setColor(0xffdce9d9);c.drawCircle(.69f,-.12f,.102f,p);
        p.setColor(0xff16292f);c.drawCircle(.72f,-.12f,.068f,p);
        p.setColor(0xfff4ffff);c.drawCircle(.74f,-.15f,.022f,p);
        c.restoreToCount(saved);
    }
    private void photoFish(Canvas c,float phase,float aspect,int i,Bitmap sprite,boolean registered){
        int k=5*i;
        float xx=fishFrame[k],yy=fishFrame[k+1],facing=fishFrame[k+2];
        if(!registered&&Math.abs(facing)<.01f)return;
        float r=.052f*sizes[i]*(registered?AquariumDepth.scale(ys[i]):.7f+ys[i]*.6f);
        float width=registered?AquariumDepth.turnWidth(facing):facing;
        int saved=c.save();c.translate(xx,yy);c.scale(r*width,r*aspect*.5f);
        // Right-facing fish. Only the rear third flexes; head remains registered.
        float beat=fishFrame[k+3];
        for(int y=0;y<=4;y++)for(int x=0;x<=8;x++){
            float u=x/8f,v=y/4f,tailWeight=Math.max(0,1-u*3);
            int vertex=2*(y*9+x);
            spriteMesh[vertex]=-1+2*u;
            spriteMesh[vertex+1]=-1+2*v+beat*.55f*tailWeight*tailWeight;
        }
        int lightIndex=Math.round(7*fishFrame[k+4]);
        spritePaint.setColorFilter(fishLights[lightIndex]);
        spritePaint.setAlpha(registered?AquariumDepth.turnAlpha(facing):255);
        try{c.drawBitmapMesh(sprite,8,4,spriteMesh,0,null,0,spritePaint);}
        finally{spritePaint.setAlpha(255);spritePaint.setColorFilter(null);c.restoreToCount(saved);}
    }
    private void photoPlants(Canvas c,float phase,float aspect,Bitmap[] sprites,boolean front,boolean registered){
        for(int i=0;i<(weak?3:6);i++){
            int slot=registered?RegisteredPlantAssets.slot(weak,i):i;
            int index=front?slot:slot+6;
            boolean grass=registered&&sprites.length>4&&sprites[4]!=null&&(slot%2==1);
            Bitmap sprite=grass?sprites[4]:sprites[3];
            float x=registered?RegisteredAquariumMotion.plantX(slot,front):.08f+xs[index]*.84f;
            float h=(front?.20f:.14f)*sizes[index]*(grass?1.12f:1f),base=front?.99f:.87f;
            int saved=c.save();c.translate(x,base);c.scale(AquariumBatch.plantWidth(h,aspect),h);
            // Deform the upper leaves progressively, keeping the entire root row fixed.
            NaturalMotion.plantMesh(plantMesh,4,8,phase,index,x,weak?.65f:1f);
            try{c.drawBitmapMesh(sprite,4,8,plantMesh,0,null,0,spritePaint);}
            finally{c.restoreToCount(saved);}
        }
    }
    void draw(Canvas c,float phase,float aspect){
        AquariumBatch.fish(xs,ys,fishFrame.length/5,phase,fishFrame);
        rect(c,water,0,0,1,1);light(c,phase);floor(c,phase);plants(c,phase,false);
        for(int i=0;i<AquariumMotion.fish(weak);i++)fish(c,phase,aspect,i);
        plants(c,phase,true);bubbles(c,phase,aspect);
    }
    void drawPhotoOverlay(Canvas c,float phase,float aspect,Bitmap[] sprites){drawPhotoOverlay(c,phase,aspect,sprites,false);}
    void drawPhotoOverlay(Canvas c,float phase,float aspect,Bitmap[] sprites,boolean registered){
        AquariumBatch.fish(xs,ys,fishFrame.length/5,phase,fishFrame);
        if(registered)RegisteredAquariumMotion.fish(fishFrame);
        light(c,phase);caustics(c,phase);
        photoPlants(c,phase,aspect,sprites,false,registered);
        for(int slot=0;slot<photoFishOrder.length;slot++){
            int i=registered?photoFishOrder[slot]:slot;
            photoFish(c,phase,aspect,i,sprites[i%3],registered);
        }
        photoPlants(c,phase,aspect,sprites,true,registered);
        bubbles(c,phase,aspect,registered);
    }
    private void bubbles(Canvas c,float phase,float aspect){bubbles(c,phase,aspect,false);}
    private void bubbles(Canvas c,float phase,float aspect,boolean registered){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.0011f);
        AquariumBatch.bubbles(xs,ys,sizes,bubbleFrame.length/4,phase,bubbleFrame);
        if(registered)RegisteredAquariumMotion.bubbles(bubbleFrame);
        int end=4*optional(bubbleFrame.length/4);
        for(int i=0;i<end;i+=4){
            float x=bubbleFrame[i],y=bubbleFrame[i+1],r=bubbleFrame[i+2],alpha=bubbleFrame[i+3];
            if(alpha<=0)continue;
            p.setColor(0xffc7edf0);p.setAlpha(Math.round(100*alpha));
            c.drawOval(x-r,y-r*aspect,x+r,y+r*aspect,p);
            if(pressureTier<3){
                p.setColor(0xffedfafa);p.setAlpha(Math.round(145*alpha));
                c.drawArc(x-r*.72f,y-r*aspect*.72f,x+r*.72f,y+r*aspect*.72f,195,65,false,p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }
}
