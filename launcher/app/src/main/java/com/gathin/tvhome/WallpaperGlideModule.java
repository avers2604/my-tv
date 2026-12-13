package com.gathin.tvhome;

import android.content.Context;
import androidx.annotation.NonNull;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.load.engine.bitmap_recycle.LruArrayPool;
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool;
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory;
import com.bumptech.glide.load.engine.cache.LruResourceCache;
import com.bumptech.glide.module.AppGlideModule;

/** Only local normal-profile theme images use this cache. No startup preload or network. */
@GlideModule
public final class WallpaperGlideModule extends AppGlideModule {
    @Override public void applyOptions(@NonNull Context context,@NonNull GlideBuilder builder){
        builder.setDiskCache(new InternalCacheDiskCacheFactory(context,"mytv_wallpapers",32L*1024*1024));
        builder.setMemoryCache(new LruResourceCache(0));
        builder.setBitmapPool(new LruBitmapPool(4L*1024*1024));
        builder.setArrayPool(new LruArrayPool(1024*1024));
    }
    @Override public boolean isManifestParsingEnabled(){return false;}
}
