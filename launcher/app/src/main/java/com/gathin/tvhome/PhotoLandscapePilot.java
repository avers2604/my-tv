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

/** Optional local fixed-camera landscape pilot. Missing/invalid asset keeps the existing procedural scene. */
final class PhotoLandscapePilot {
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
    private PhotoWaterMotion.Profile wanted;
    private boolean visible,busy,attempted;
    private int generation;

    PhotoLandscapePilot(Context context,boolean weak,Runnable redraw){
        this.context=context.getApplicationContext();this.weak=weak;this.redraw=redraw;
        columns=weak?12:24;rows=weak?8:16;
        vertices=new float[(columns+1)*(rows+1)*2];
    }
    // Main-thread only. Keep the current asset across short focus losses, but start no hidden decode.
    private static PhotoWaterMotion.Profile profile(LiveSceneOptions.Scene scene){
        if(scene==LiveSceneOptions.Scene.LAKE)return PhotoWaterMotion.Profile.LAKE;
        if(scene==LiveSceneOptions.Scene.CITY)return PhotoWaterMotion.Profile.CITY;
        if(scene==LiveSceneOptions.Scene.COAST)return PhotoWaterMotion.Profile.COAST;
        return null;
    }
    void update(LiveSceneOptions.Scene scene,boolean active){
        PhotoWaterMotion.Profile next=profile(scene);
        if(next!=wanted){
            clear();
            wanted=next;
        }
        visible=active&&wanted!=null;request();
    }
    void clear(){
        if(wanted!=null||bitmap!=null||attempted)generation++;
        wanted=null;visible=false;attempted=false;bitmap=null;
    }
    private void request(){
        if(wanted==null||!visible||busy||attempted||bitmap!=null)return;
        attempted=true;busy=true;int token=generation;
        PhotoWaterMotion.Profile requested=wanted;
        new Thread(()->{
            Bitmap result=load(requested);
            main.post(()->{
                busy=false;
                if(token==generation&&wanted==requested){
                    bitmap=result;
                    if(visible)redraw.run();
                }else if(result!=null)result.recycle();
                request();
            });
        },"mytv-photo-landscape").start();
    }
    // The deformation masks are calibrated to these exact masters, not arbitrary photographs.
    private String expectedDigest(PhotoWaterMotion.Profile profile){
        switch(profile){
            case CITY:return weak?"ccd93b757e22737faa76a234793f8fe3f45ebbe73d9141ae46670747fcad1a1b":
                "a800a0bfd85cc02dd4daafbb67d57b4555fd6b301a1b9ad14de7c8497106924d";
            case COAST:return weak?"b17501ec8ca56ca0de031e2ebe470fba735bbefac4e9ef3384165adf1ff63cfa":
                "8a5dd58afd9107681b1fda96509c5e67ad5ab7772234d4a8ac46afad937345e5";
            default:return weak?"bfe900f6a82fde0415373599c3951b18a9c0fe616aea7ba22ef03c54d4f2cd40":
                "889d823d0f31b5a02cdccf746e516546af2ad74e0f43e69a171c37f2165f6d21";
        }
    }
    private static String sha256(byte[] data)throws java.security.NoSuchAlgorithmException{
        byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(data);
        char[] result=new char[64];
        String hex="0123456789abcdef";
        for(int i=0;i<digest.length;i++){
            result[i*2]=hex.charAt((digest[i]>>>4)&15);result[i*2+1]=hex.charAt(digest[i]&15);
        }
        return new String(result);
    }
    private Bitmap load(PhotoWaterMotion.Profile profile){
        try{
            File directory=Config.dir(context);
            if(directory==null)return null;
            String relative="photo-pilot/"+(weak?"lite/":"full/")+profile.file+".webp";
            File file=new File(directory,relative);
            File expected=new File(directory.getCanonicalFile(),relative);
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
            if(!expectedDigest(profile).equals(sha256(data)))return null;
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
    boolean draw(LiveSceneOptions.Scene scene,Canvas c,float aspect,float phase,float strength){
        if(bitmap==null||wanted==null||profile(scene)!=wanted)return false;
        int save=c.save();
        // Keep the 16:9 master geometry; center crop only to cover a non-16:9 display.
        float sx=Math.max(1,ASPECT/aspect),sy=Math.max(1,aspect/ASPECT);
        c.clipRect(0,0,1,1);
        c.translate((1-sx)/2,(1-sy)/2);c.scale(sx,sy);
        PhotoWaterMotion.mesh(wanted,vertices,columns,rows,phase,strength);
        c.drawBitmapMesh(bitmap,columns,rows,vertices,0,null,0,paint);
        c.restoreToCount(save);
        return true;
    }
}
