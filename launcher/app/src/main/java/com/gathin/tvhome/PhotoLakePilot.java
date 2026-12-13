package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;

/** Optional local lake pilot. Missing/invalid asset keeps the existing procedural scene. */
final class PhotoLakePilot {
    private static final int LIMIT=1024*1024;
    private static final float ASPECT=16f/9f;
    private final Context context;
    private final boolean weak;
    private final Runnable redraw;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int columns,rows;
    private final float[] vertices;
    private Bitmap bitmap;
    private boolean wanted,visible,busy,attempted;
    private int generation;

    PhotoLakePilot(Context context,boolean weak,Runnable redraw){
        this.context=context.getApplicationContext();this.weak=weak;this.redraw=redraw;
        columns=weak?12:24;rows=weak?8:16;
        vertices=new float[(columns+1)*(rows+1)*2];
    }
    // Main-thread only. Keep the current asset across short focus losses, but start no hidden decode.
    void update(boolean lake,boolean active){
        if(!lake){clear();return;}
        wanted=true;visible=active;request();
    }
    void clear(){
        if(wanted||bitmap!=null||attempted)generation++;
        wanted=false;visible=false;attempted=false;bitmap=null;
    }
    private void request(){
        if(!wanted||!visible||busy||attempted||bitmap!=null)return;
        attempted=true;busy=true;int token=generation;
        new Thread(()->{
            Bitmap result=load();
            main.post(()->{
                busy=false;
                if(token==generation&&wanted){
                    bitmap=result;
                    if(visible)redraw.run();
                }else if(result!=null)result.recycle();
                request();
            });
        },"mytv-photo-lake").start();
    }
    private Bitmap load(){
        try{
            File directory=Config.dir(context);
            if(directory==null)return null;
            File file=new File(directory,weak?"photo-pilot/lite/lake.webp":"photo-pilot/full/lake.webp");
            File expected=new File(directory.getCanonicalFile(),weak?"photo-pilot/lite/lake.webp":"photo-pilot/full/lake.webp");
            if(!file.getCanonicalFile().equals(expected)||!file.isFile()
                    ||file.length()<=0||file.length()>LIMIT)return null;
            byte[] data;
            try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;
                while((n=in.read(buffer))!=-1){
                    if(out.size()+n>LIMIT)return null;
                    out.write(buffer,0,n);
                }
                data=out.toByteArray();
            }
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(data,0,data.length,options);
            int w=weak?960:1600,h=weak?540:900;
            if(options.outWidth!=w||options.outHeight!=h||!"image/webp".equals(options.outMimeType))return null;
            options.inJustDecodeBounds=false;
            options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            options.inPreferredColorSpace=android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB);
            return BitmapFactory.decodeByteArray(data,0,data.length,options);
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    boolean draw(Canvas c,float aspect,float phase,float strength){
        if(bitmap==null)return false;
        int save=c.save();
        // Keep the 16:9 master geometry; center crop only to cover a non-16:9 display.
        float sx=Math.max(1,ASPECT/aspect),sy=Math.max(1,aspect/ASPECT);
        c.clipRect(0,0,1,1);
        c.translate((1-sx)/2,(1-sy)/2);c.scale(sx,sy);
        PhotoLakeMotion.mesh(vertices,columns,rows,phase,strength);
        c.drawBitmapMesh(bitmap,columns,rows,vertices,0,null,0,paint);
        c.restoreToCount(save);
        return true;
    }
}
