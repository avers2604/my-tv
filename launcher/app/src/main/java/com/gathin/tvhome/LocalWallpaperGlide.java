package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.load.PreferredColorSpace;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.Downsampler;
import com.bumptech.glide.request.FutureTarget;
import com.bumptech.glide.signature.ObjectKey;
import java.io.File;
import java.util.concurrent.TimeUnit;

/** Worker-only, local File model. Returned copy belongs to WallpaperPlayer, never to Glide's pool. */
final class LocalWallpaperGlide {
    private LocalWallpaperGlide(){}
    static Bitmap load(Context context,File file,int width,int height,Bitmap.Config config,boolean mutable){
        RequestManager manager=null;
        FutureTarget<Bitmap> target=null;
        try{
            long bytes=file.length(),modified=file.lastModified();
            manager=Glide.with(context.getApplicationContext());
            boolean trueColor=config==Bitmap.Config.ARGB_8888;
            target=manager.asBitmap().load(file)
                .signature(new ObjectKey(WallpaperLoadPolicy.signature(bytes,modified,trueColor)))
                .format(trueColor?DecodeFormat.PREFER_ARGB_8888:DecodeFormat.PREFER_RGB_565)
                .set(Downsampler.PREFERRED_COLOR_SPACE,PreferredColorSpace.SRGB)
                .disallowHardwareConfig().centerCrop()
                .encodeFormat(Bitmap.CompressFormat.PNG)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE).skipMemoryCache(true)
                .submit(width,height);
            Bitmap source=target.get(8,TimeUnit.SECONDS);
            if(source==null||source.getWidth()!=width||source.getHeight()!=height||
                    file.length()!=bytes||file.lastModified()!=modified||Thread.currentThread().isInterrupted())return null;
            return source.copy(config,mutable);
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();return null;
        }catch(Exception|OutOfMemoryError|LinkageError e){
            return null;
        }finally{
            if(manager!=null&&target!=null)manager.clear(target);
        }
    }
}
