package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Main-thread ownership of the cache and request queue. Only the private bitmap goes to the worker. */
final class HeroArtLoader {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArtworkRequestGate gate=new ArtworkRequestGate();
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(192*1024){
        @Override protected int sizeOf(String key,Bitmap image){return image.getAllocationByteCount();}
    };
    private Request pending;
    private boolean busy,closed;
    private static final class Request {
        final long ticket; final String key; final Bitmap snapshot; final Consumer<Bitmap> publish;
        Request(long ticket,String key,Bitmap snapshot,Consumer<Bitmap> publish){
            this.ticket=ticket;this.key=key;this.snapshot=snapshot;this.publish=publish;
        }
    }

    void request(String key,Drawable artwork,Consumer<Bitmap> publish){
        if(closed||key==null||gate.requested(key))return;
        long ticket=gate.request(key);
        dropPending();
        Bitmap cached=cache.get(key);
        if(cached!=null){publish.accept(cached);return;}
        Bitmap snapshot=HeroArt.snapshot(artwork);
        if(snapshot==null){publish.accept(null);return;}
        pending=new Request(ticket,key,snapshot,publish);
        pump();
    }
    private void pump(){
        if(busy||closed||pending==null)return;
        Request request=pending;pending=null;busy=true;
        worker.execute(()->{
            Bitmap result=null;
            try{
                android.os.Trace.beginSection("MyTV.heroArt.soften");
                try{result=HeroArt.soften(request.snapshot);}
                finally{android.os.Trace.endSection();}
            }catch(RuntimeException|OutOfMemoryError ignored){}
            final Bitmap image=result;
            main.post(()->{
                busy=false;
                if(!closed&&gate.current(request.ticket)){
                    if(image!=null)cache.put(request.key,image);
                    request.publish.accept(image);
                }else if(image!=null){
                    // Never displayed or cached; this private result can be recycled.
                    image.recycle();
                }
                pump();
            });
        });
    }
    private void dropPending(){
        if(pending!=null){pending.snapshot.recycle();pending=null;}
    }
    void cancel(){gate.invalidate();dropPending();}
    void clear(){cancel();cache.evictAll();}
    void close(){
        closed=true;clear();
        // One in-flight private bitmap is allowed to finish; its invalidated result is discarded.
        worker.shutdown();
    }
}
