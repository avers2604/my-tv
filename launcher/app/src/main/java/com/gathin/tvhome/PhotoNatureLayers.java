package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.util.Random;

/** Small, master-bound atmospheric overlays. Created off the UI thread, no per-frame images. */
final class PhotoNatureLayers {
    private final Bitmap[] sky;
    private final float[] leafX,leafY;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF unit=new RectF(0,0,1,1);
    private final Path leaf=new Path();
    private PhotoNatureLayers(Bitmap[] sky,float[] leafX,float[] leafY){
        this.sky=sky;this.leafX=leafX;this.leafY=leafY;
        leaf.moveTo(-1,0);leaf.quadTo(-.25f,-.9f,1,0);
        leaf.quadTo(.2f,.9f,-1,0);leaf.close();
    }
    static PhotoNatureLayers create(Bitmap mask,boolean weak,boolean experimental){
        int w=mask.getWidth(),h=mask.getHeight();
        int[] pixels=new int[w*h],out=new int[w*h];
        mask.getPixels(pixels,0,w,0,0,w,h);
        boolean hasSky=false;
        int valid=0;
        for(int pixel:pixels){
            int a=pixel>>>24;
            hasSky|=a>0&&((pixel>>>16)&255)>0;
            if(a>200&&((pixel>>>8)&255)>200)valid++;
        }
        Bitmap[] sky=hasSky?new Bitmap[PhotoNatureMotion.SKY_FRAMES]:null;
        try{
            if(sky!=null){
                SkyNative.Session session=new SkyNative.Session(pixels,w,h,experimental&&!weak);
                long started=experimental?android.os.SystemClock.elapsedRealtimeNanos():0;
                int nativeFrames=0;
                for(int f=0;f<sky.length;f++){
                    if(session.fill(out,f))nativeFrames++;
                    sky[f]=Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
                }
                if(experimental)android.util.Log.i("MyTvSkyNative","frames="+nativeFrames+"/"+sky.length+
                    " elapsedMs="+(android.os.SystemClock.elapsedRealtimeNanos()-started)/1_000_000L);
            }
            int n=valid==0?0:Math.min(valid,weak?5:12);
            float[] xx=new float[n],yy=new float[n];
            if(n>0){
                Random random=new Random(1909);
                int[] eligible=new int[valid];int k=0;
                for(int i=0;i<pixels.length;i++){
                    int pixel=pixels[i];
                    if((pixel>>>24)>200&&((pixel>>>8)&255)>200)eligible[k++]=i;
                }
                for(int i=0;i<n;i++){
                    int pick=i+random.nextInt(valid-i),v=eligible[pick];
                    eligible[pick]=eligible[i];eligible[i]=v;
                    xx[i]=(v%w+.5f)/w;yy[i]=(v/w+.5f)/h;
                }
            }
            return new PhotoNatureLayers(sky,xx,yy);
        }catch(RuntimeException|OutOfMemoryError ex){
            if(sky!=null)for(Bitmap b:sky)if(b!=null)b.recycle();
            return null;
        }
    }
    void discard(){if(sky!=null)for(Bitmap b:sky)if(b!=null)b.recycle();}
    void draw(Canvas c,float phase,float aspect,float cloud,float night,float wind,LandscapeSeason season){
        if(sky!=null){
            float frame=PhotoNatureMotion.framePosition(phase);
            int i=(int)frame%sky.length,j=(i+1)%sky.length;
            float blend=frame-(int)frame;
            int alpha=PhotoNatureMotion.cloudAlpha(cloud,night);
            if(alpha>0){
                p.setAlpha(Math.round(alpha*(1-blend)));c.drawBitmap(sky[i],null,unit,p);
                p.setAlpha(Math.round(alpha*blend));c.drawBitmap(sky[j],null,unit,p);
            }
        }
        if(season!=LandscapeSeason.AUTUMN)return;
        for(int i=0;i<leafX.length;i++){
            float t=PhotoNatureMotion.leafProgress(phase,i,leafX[i]);
            float x=leafX[i]+PhotoNatureMotion.leafDrift(t,i,wind);
            float y=leafY[i]+(.97f-leafY[i])*t;
            float size=.003f+.0013f*(i%3);
            int save=c.save();c.translate(x,y);c.scale(size,size*aspect);
            c.rotate(120*(float)Math.sin(t*12+i));
            p.setColor(i%3==0?0xffba702f:i%3==1?0xffd0a04a:0xff9a4825);
            p.setAlpha(Math.round(190*PhotoNatureMotion.leafFade(t)*(1-.55f*PhotoNatureMotion.unit(night))));
            c.drawPath(leaf,p);c.restoreToCount(save);
        }
        p.setAlpha(255);
    }
}
