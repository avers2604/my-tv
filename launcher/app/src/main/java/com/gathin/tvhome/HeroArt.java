package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * The cinematic shelf's backdrop: an app's artwork reduced to 48×27 pixels, saturated and smoothed,
 * then stretched over the screen by its ImageView. Bilinear filtering of an image that small is a
 * blur that costs one tiny texture; a real blur would mean RenderScript or a shader pass per frame,
 * which a 1 GB TV cannot spare.
 */
final class HeroArt {
    static final int W = 48, H = 27;
    private static final float SATURATION = 1.7f;

    private HeroArt() {
    }

    /** Snapshot on the UI thread, never hand a shared Drawable to a worker. */
    static Bitmap snapshot(Drawable live) {
        if(live==null)return null;
        Bitmap big=null;
        try{
            Drawable d=live.getConstantState()!=null?live.getConstantState().newDrawable().mutate():live;
            Rect saved=new Rect(d.getBounds());
            big=Bitmap.createBitmap(W*4,H*4,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(big);canvas.drawColor(Color.BLACK);
            try{d.setBounds(0,0,big.getWidth(),big.getHeight());d.draw(canvas);}
            finally{d.setBounds(saved);}
            return big;
        }catch(RuntimeException|OutOfMemoryError e){
            if(big!=null)big.recycle();
            return null;
        }
    }

    /** Consume a private snapshot on the worker; preserve the original blur algorithm. */
    static Bitmap soften(Bitmap big) {
        Bitmap half=null,small=null,out=null;
        boolean success=false;
        try{
            // Halve twice: each filtered halving averages 2×2 pixels.
            half=Bitmap.createScaledBitmap(big,W*2,H*2,true);
            small=Bitmap.createScaledBitmap(half,W,H,true);
            int[] px=new int[W*H];
            small.getPixels(px,0,W,0,0,W,H);
            saturate(px);
            int[] scratch=new int[px.length];
            for(int pass=0;pass<3;pass++){
                boxBlur(px,scratch,W,H,true);
                boxBlur(scratch,px,W,H,false);
            }
            out=small.isMutable()?small:small.copy(Bitmap.Config.ARGB_8888,true);
            if(out==null)return null;
            out.setPixels(px,0,W,0,0,W,H);
            success=true;
            return out;
        }finally{
            big.recycle();
            if(half!=null)half.recycle();
            if(small!=null&&small!=out)small.recycle();
            if(!success&&out!=null)out.recycle();
        }
    }

    private static void saturate(int[] px) {
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            int r = Color.red(p), g = Color.green(p), b = Color.blue(p);
            float lum = 0.2126f * r + 0.7152f * g + 0.0722f * b;
            px[i] = Color.rgb(clamp(lum + (r - lum) * SATURATION), clamp(lum + (g - lum) * SATURATION),
                    clamp(lum + (b - lum) * SATURATION));
        }
    }

    private static int clamp(float v) {
        return v < 0 ? 0 : v > 255 ? 255 : Math.round(v);
    }

    /** A five-pixel box blur, with the edge pixel repeated outside the image. */
    static void boxBlur(int[] input, int[] output, int width, int height, boolean horizontal) {
        int lines = horizontal ? height : width;
        int length = horizontal ? width : height;
        int stride = horizontal ? 1 : width;
        for (int line = 0; line < lines; line++) {
            int start = horizontal ? line * width : line;
            int first = input[start];
            int second = input[start + Math.min(1, length - 1) * stride];
            int third = input[start + Math.min(2, length - 1) * stride];
            int red = 3 * ((first >> 16) & 255) + ((second >> 16) & 255) + ((third >> 16) & 255);
            int green = 3 * ((first >> 8) & 255) + ((second >> 8) & 255) + ((third >> 8) & 255);
            int blue = 3 * (first & 255) + (second & 255) + (third & 255);
            for (int i = 0; i < length; i++) {
                output[start + i * stride] = 0xFF000000 | (red / 5 << 16) | (green / 5 << 8) | blue / 5;
                int outgoing = input[start + Math.max(0, i - 2) * stride];
                int incoming = input[start + Math.min(length - 1, i + 3) * stride];
                red += ((incoming >> 16) & 255) - ((outgoing >> 16) & 255);
                green += ((incoming >> 8) & 255) - ((outgoing >> 8) & 255);
                blue += (incoming & 255) - (outgoing & 255);
            }
        }
    }
}
