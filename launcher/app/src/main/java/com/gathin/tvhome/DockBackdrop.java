package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

/** Real backdrop blur of static artwork only; never draws the dock or captures the screen. */
final class DockBackdrop {
    private final View root;
    private final ImageView builtIn, featured;
    private final WallpaperPlayer wallpaper;
    private final int background;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint samplePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix transform = new Matrix();
    private final RectF crop = new RectF();
    private final int[] rootPosition=new int[2], gridPosition=new int[2];
    private Drawable previousBuiltIn, previousFeatured;
    private Bitmap previousWallpaper;
    private float previousAlpha=-1;
    private int previousWidth,previousHeight;
    private BitmapShader shader;
    private int sampleWidth,sampleHeight;
    private boolean sampled;

    DockBackdrop(View root,ImageView builtIn,ImageView featured,WallpaperPlayer wallpaper,int background) {
        this.root=root; this.builtIn=builtIn; this.featured=featured; this.wallpaper=wallpaper;
        this.background=background;
        paint.setAlpha(220);
    }

    /** Called on the wallpaper decode worker, before its full image is copied to hardware memory. */
    static Bitmap preview(Bitmap source) {
        if(source==null || source.isRecycled())return null;
        float scale=Math.min(1f,Math.min(192f/source.getWidth(),108f/source.getHeight()));
        int w=Math.max(1,Math.round(source.getWidth()*scale)), h=Math.max(1,Math.round(source.getHeight()*scale));
        Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        new Canvas(bitmap).drawBitmap(source,null,new RectF(0,0,w,h),new Paint(Paint.FILTER_BITMAP_FLAG));
        return bitmap;
    }

    void clear() {
        shader=null;paint.setShader(null);sampled=false;
        previousWallpaper=null;previousBuiltIn=null;previousFeatured=null;
    }

    private static Drawable visible(ImageView view) {
        return view!=null && view.getVisibility()==View.VISIBLE && view.getWidth()>0 && view.getHeight()>0
                ?view.getDrawable():null;
    }

    private void update() {
        int w=root.getWidth(),h=root.getHeight();
        if(w<=0||h<=0)return;
        Drawable first=visible(builtIn),poster=visible(featured);
        Bitmap local=wallpaper==null?null:wallpaper.dockPreview();
        float alpha=poster==null?0:featured.getAlpha();
        if(sampled&&first==previousBuiltIn&&poster==previousFeatured&&local==previousWallpaper
                &&alpha==previousAlpha&&w==previousWidth&&h==previousHeight)return;
        sampled=true;previousBuiltIn=first;previousFeatured=poster;previousWallpaper=local;
        previousAlpha=alpha;previousWidth=w;previousHeight=h;
        shader=null;paint.setShader(null);
        if(first==null&&poster==null&&local==null)return;
        float scale=Math.min(192f/w,108f/h);
        sampleWidth=Math.max(1,Math.round(w*scale));sampleHeight=Math.max(1,Math.round(h*scale));
        try {
            Bitmap image=Bitmap.createBitmap(sampleWidth,sampleHeight,Bitmap.Config.ARGB_8888);
            Canvas sample=new Canvas(image);
            sample.drawColor(background|0xff000000);
            sample.scale(sampleWidth/(float)w,sampleHeight/(float)h);
            // The local wallpaper view sits below the built-in view in the real layout.
            if(local!=null&&!local.isRecycled()){
                float zoom=Math.max(w/(float)local.getWidth(),h/(float)local.getHeight());
                float sw=local.getWidth()*zoom,sh=local.getHeight()*zoom;
                crop.set((w-sw)/2,(h-sh)/2,(w+sw)/2,(h+sh)/2);
                sample.drawBitmap(local,null,crop,samplePaint);
            }
            if(first!=null)builtIn.draw(sample);
            if(poster!=null&&alpha>0){
                int save=sample.saveLayerAlpha(0,0,w,h,Math.round(alpha*255));
                featured.draw(sample);
                sample.restoreToCount(save);
            }
            int[] pixels=new int[sampleWidth*sampleHeight];
            image.getPixels(pixels,0,sampleWidth,0,0,sampleWidth,sampleHeight);
            DockBlur.apply(pixels,new int[pixels.length],sampleWidth,sampleHeight,3);
            image.setPixels(pixels,0,sampleWidth,0,0,sampleWidth,sampleHeight);
            shader=new BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            paint.setShader(shader);
        } catch(RuntimeException|OutOfMemoryError unavailable) {
            // Some OEM/hardware-only drawables cannot draw on a software canvas. Keep translucent tint.
            shader=null;paint.setShader(null);
        }
    }

    boolean draw(Canvas canvas,View grid,RectF rect,float radius) {
        update();
        if(shader==null)return false;
        root.getLocationInWindow(rootPosition);grid.getLocationInWindow(gridPosition);
        transform.setScale(root.getWidth()/(float)sampleWidth,root.getHeight()/(float)sampleHeight);
        transform.postTranslate(rootPosition[0]-gridPosition[0],rootPosition[1]-gridPosition[1]);
        shader.setLocalMatrix(transform);
        canvas.drawRoundRect(rect,radius,radius,paint);
        return true;
    }
}
