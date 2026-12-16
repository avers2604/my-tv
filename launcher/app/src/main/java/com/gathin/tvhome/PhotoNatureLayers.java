package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Small, master-bound atmospheric overlays. Created off the UI thread, no per-frame images. */
final class PhotoNatureLayers {
    private final Bitmap[] sky,shadows;
    private final Bitmap sunlight;
    private final float[] leafX,leafY;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF unit=new RectF(0,0,1,1);
    private final Path leaf=new Path();
    private PhotoNatureLayers(Bitmap[] sky,Bitmap[] shadows,Bitmap sunlight,float[] leafX,float[] leafY){
        this.sky=sky;this.shadows=shadows;this.sunlight=sunlight;this.leafX=leafX;this.leafY=leafY;
        leaf.moveTo(-1,0);leaf.quadTo(-.25f,-.9f,1,0);
        leaf.quadTo(.2f,.9f,-1,0);leaf.close();
    }
    static PhotoNatureLayers create(Bitmap mask,boolean weak,boolean experimental,PhotoLoadTicket ticket){
        ticket.checkOptional();
        int w=mask.getWidth(),h=mask.getHeight();
        int[] pixels=new int[w*h];
        mask.getPixels(pixels,0,w,0,0,w,h);
        boolean hasSky=false,hasShadow=false;
        for(int pixel:pixels){
            int a=pixel>>>24;
            hasSky|=a>0&&((pixel>>>16)&255)>0;
            hasShadow|=a>0&&((pixel>>>8)&255)>0&&((pixel>>>16)&255)<255;
        }
        Bitmap[] sky=hasSky?new Bitmap[PhotoNatureMotion.SKY_FRAMES]:null;
        Bitmap[] shadows=null;
        Bitmap sunlight=null;
        try{
            if(sky!=null){
                long skyStart=ticket.startStage();
                try{
                int[] out=new int[w*h];
                SkyNative.Session session=new SkyNative.Session(pixels,w,h,experimental&&!weak);
                long started=experimental?android.os.SystemClock.elapsedRealtimeNanos():0;
                int nativeFrames=0;
                for(int f=0;f<sky.length;f++){
                    ticket.checkOptional();
                    if(session.fill(out,f))nativeFrames++;
                    sky[f]=Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
                }
                ticket.recordBackend(PhotoBackendStats.Kind.SKY,sky.length,nativeFrames,experimental&&!weak);
                if(experimental)android.util.Log.i("MyTvSkyNative","frames="+nativeFrames+"/"+sky.length+
                    " elapsedMs="+(android.os.SystemClock.elapsedRealtimeNanos()-started)/1_000_000L);
                }finally{ticket.finishStage(PhotoLoadTiming.Stage.SKY,skyStart);}
            }
            int[] lightingScratch=null;
            if(!weak&&hasShadow){
                try{
                    shadows=new Bitmap[2];
                    lightingScratch=new int[w*h];
                    int[] out=lightingScratch;
                    for(int f=0;f<shadows.length;f++){
                        ticket.checkOptional();
                        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                            int k=y*w+x;
                            out[k]=PhotoCloudShadow.pixel(pixels[k],(x+.5f)/w,(y+.5f)/h,f);
                        }
                        shadows[f]=Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
                    }
                }catch(OutOfMemoryError unavailable){
                    recycle(shadows);shadows=null;
                }
            }
            if(!weak&&hasShadow){
                try{
                    ticket.checkOptional();
                    int[] out=lightingScratch!=null?lightingScratch:new int[w*h];
                    for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                        int k=y*w+x;
                        out[k]=PhotoSunlight.pixel(pixels[k],(x+.5f)/w,(y+.5f)/h);
                    }
                    sunlight=Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
                }catch(OutOfMemoryError unavailable){
                    if(sunlight!=null)sunlight.recycle();
                    sunlight=null;
                }
            }
            ticket.checkOptional();
            int[] selected=PhotoLeafSelection.select(pixels,weak?5:12);
            float[] xx=new float[selected.length],yy=new float[selected.length];
            for(int i=0;i<selected.length;i++){
                int v=selected[i];
                xx[i]=(v%w+.5f)/w;yy[i]=(v/w+.5f)/h;
            }
            return new PhotoNatureLayers(sky,shadows,sunlight,xx,yy);
        }catch(RuntimeException|OutOfMemoryError ex){
            recycle(sky);recycle(shadows);if(sunlight!=null)sunlight.recycle();
            return null;
        }
    }
    private static void recycle(Bitmap[] frames){if(frames!=null)for(Bitmap b:frames)if(b!=null)b.recycle();}
    private void drawLayer(Canvas c,Bitmap bitmap,int alpha){
        if(alpha<=0)return;
        p.setAlpha(alpha);c.drawBitmap(bitmap,null,unit,p);
    }
    void discard(){recycle(sky);recycle(shadows);if(sunlight!=null)sunlight.recycle();}
    void draw(Canvas c,float phase,float aspect,float cloud,float night,float wind,LandscapeSeason season){
        draw(c,phase,aspect,cloud,night,wind,season,0);
    }
    void draw(Canvas c,float phase,float aspect,float cloud,float night,float wind,LandscapeSeason season,int sunAlpha){
        draw(c,phase,aspect,cloud,night,wind,season,sunAlpha,false,0);
    }
    void draw(Canvas c,float phase,float aspect,float cloud,float night,float wind,LandscapeSeason season,int sunAlpha,boolean weak,int tier){
        if(!AmbientPhotoDetail.nature(tier))return;
        if(sky!=null){
            float frame=PhotoNatureMotion.framePosition(phase);
            int i=(int)frame%sky.length,j=(i+1)%sky.length;
            float blend=frame-(int)frame;
            int alpha=PhotoNatureMotion.cloudAlpha(cloud,night);
            if(alpha>0){
                drawLayer(c,sky[i],Math.round(alpha*(1-blend)));
                drawLayer(c,sky[j],Math.round(alpha*blend));
            }
        }
        if(shadows!=null&&AmbientPhotoDetail.cloudShadows(tier)){
            int alpha=PhotoCloudShadow.opacity(cloud,night);
            if(alpha>0){
                float blend=PhotoCloudShadow.blend(phase);
                drawLayer(c,shadows[0],Math.round(alpha*(1-blend)));
                drawLayer(c,shadows[1],Math.round(alpha*blend));
            }
        }
        if(sunlight!=null&&sunAlpha>0){
            drawLayer(c,sunlight,Math.min(255,sunAlpha));
        }
        if(season!=LandscapeSeason.AUTUMN){p.setAlpha(255);return;}
        for(int i=0,count=AmbientPhotoDetail.leaves(leafX.length,weak,tier);i<count;i++){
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
