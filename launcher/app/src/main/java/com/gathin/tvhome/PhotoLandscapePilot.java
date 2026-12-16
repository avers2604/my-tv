package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;

/** Optional local fixed-camera landscape pilot. Missing/invalid asset keeps the existing procedural scene. */
final class PhotoLandscapePilot {
    private static final int LIMIT=1024*1024;
    private static final PhotoDecodeGate DECODE_GATE=new PhotoDecodeGate();
    private static final long DECODE_RETRY_MS=250;
    private static final float ASPECT=16f/9f;
    private final Context context;
    private final boolean weak;
    private final Runnable redraw;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final PhotoFaultPolicy faults=new PhotoFaultPolicy();
    private final int columns,rows;
    private final float[] vertices;
    private Loaded loaded;
    private Profile wanted;
    private LandscapeSeason wantedSeason=LandscapeSeason.NEUTRAL;
    private final RectF unitRect=new RectF(0,0,1,1);
    private boolean visible,busy,attempted,loadDiagnostics,memoryPressure;
    void setLoadDiagnostics(boolean enabled){loadDiagnostics=enabled;}
    private int generation;
    private PhotoLoadTicket inFlight;
    private PhotoDecodeGate.Lease inFlightLease;
    private final Runnable decodeRetry=this::request;

    PhotoLandscapePilot(Context context,boolean weak,Runnable redraw){
        this.context=context.getApplicationContext();this.weak=weak;this.redraw=redraw;
        columns=weak?12:24;rows=weak?8:16;
        vertices=new float[(columns+1)*(rows+1)*2];
    }
    private enum Profile {
        LAKE("lake",PhotoWaterMotion.Profile.LAKE,null),
        CITY("city",PhotoWaterMotion.Profile.CITY,null),
        COAST("coast",PhotoWaterMotion.Profile.COAST,null),
        AURORA("aurora",null,PhotoLightMotion.Kind.AURORA),
        SPACE("space",null,PhotoLightMotion.Kind.SPACE),
        ABSTRACT("abstract",null,PhotoLightMotion.Kind.ABSTRACT),
        FIREPLACE("fireplace",null,null),
        AQUARIUM("aquarium",null,null),
        WINDOW("window",null,null);
        boolean domestic(){return this==FIREPLACE||this==AQUARIUM||this==WINDOW;}
        final String file;
        final PhotoWaterMotion.Profile water;
        final PhotoLightMotion.Kind light;
        Profile(String file,PhotoWaterMotion.Profile water,PhotoLightMotion.Kind light){
            this.file=file;this.water=water;this.light=light;
        }
    }
    private static final class Loaded {
        final Bitmap base;
        final Bitmap[] lights,sprites;
        PhotoNatureLayers nature; // Main thread may drop this reference after publication.
        final boolean registeredV2;
        Loaded(Bitmap base,Bitmap[] lights){this(base,lights,null,null);}
        Loaded(Bitmap base,Bitmap[] lights,Bitmap[] sprites,PhotoNatureLayers nature){
            this(base,lights,sprites,nature,false);
        }
        Loaded(Bitmap base,Bitmap[] lights,Bitmap[] sprites,PhotoNatureLayers nature,boolean registeredV2){
            this.base=base;this.lights=lights;this.sprites=sprites;this.nature=nature;this.registeredV2=registeredV2;
        }
        void dropNature(boolean unpublished){
            if(unpublished&&nature!=null)nature.discard();
            nature=null; // Never recycle a displayed bitmap; the renderer may still hold it.
        }
        // Only called on a worker result that has never been displayed.
        void discard(){
            base.recycle();
            if(lights!=null)for(Bitmap layer:lights)if(layer!=null)layer.recycle();
            if(sprites!=null)for(Bitmap layer:sprites)if(layer!=null)layer.recycle();
            dropNature(true);
        }
    }
    // Main-thread only. Keep the current asset across short focus losses, but start no hidden decode.
    private static Profile profile(LiveSceneOptions.Scene scene){
        switch(scene){
            case LAKE:return Profile.LAKE;
            case CITY:return Profile.CITY;
            case COAST:return Profile.COAST;
            case AURORA:return Profile.AURORA;
            case SPACE:return Profile.SPACE;
            case ABSTRACT:return Profile.ABSTRACT;
            case FIREPLACE:return Profile.FIREPLACE;
            case AQUARIUM:return Profile.AQUARIUM;
            case WINDOW:return Profile.WINDOW;
            default:return null;
        }
    }
    void setMemoryPressure(boolean pressure){
        if(memoryPressure==pressure)return;
        memoryPressure=pressure;
        if(!pressure)return; // Restore optional details on a later normal scene/season load.
        if(inFlight!=null){
            inFlight.reduceMemory();
            if(wanted!=null&&PhotoSeasonPixels.supports(wanted.file))loaded=null;
        }
        if(loaded!=null)loaded.dropNature(false);
        if(visible)redraw.run();
    }
    void update(LiveSceneOptions.Scene scene,boolean active,LandscapeSeason season){
        if(!faults.baseAllowed())return;
        Profile next=profile(scene);
        LandscapeSeason nextSeason=next!=null&&PhotoSeasonPixels.supports(next.file)&&season!=null
            ?season:LandscapeSeason.NEUTRAL;
        if(next!=wanted){
            clear();
            wanted=next;wantedSeason=nextSeason;
        }else if(nextSeason!=wantedSeason){
            // Keep the last frame unless the system is under memory pressure.
            if(memoryPressure)loaded=null;
            cancelPending();wantedSeason=nextSeason;generation++;attempted=false;
        }
        if(!active)cancelPending();
        visible=active&&wanted!=null;request();
    }
    private void cancelPending(){
        main.removeCallbacks(decodeRetry);
        if(inFlight!=null)inFlight.cancel();
    }
    void clear(){
        cancelPending();
        if(wanted!=null||loaded!=null||attempted)generation++;
        wanted=null;wantedSeason=LandscapeSeason.NEUTRAL;visible=false;attempted=false;loaded=null;
    }
    private void request(){
        // If publication could not be posted, the worker released its slot itself.
        // Reconcile on the next main-thread update without retrying a failed generation.
        if(busy&&inFlightLease!=null&&!inFlightLease.active()){
            busy=false;inFlight=null;inFlightLease=null;
        }
        if(!faults.baseAllowed()||wanted==null||!visible||busy||attempted)return;
        final PhotoDecodeGate.Lease lease;
        try{lease=DECODE_GATE.tryAcquire();}
        catch(OutOfMemoryError unavailable){attempted=true;return;}
        if(lease==null){
            // No queued decode or captured old scene. One cancellable retry per visible view.
            if(!main.hasCallbacks(decodeRetry))main.postDelayed(decodeRetry,DECODE_RETRY_MS);
            return;
        }
        main.removeCallbacks(decodeRetry);
        attempted=true;busy=true;int token=generation;
        Profile requested=wanted;
        LandscapeSeason requestedSeason=wantedSeason;
        inFlightLease=lease;
        try{
            PhotoLoadTicket ticket=new PhotoLoadTicket(loadDiagnostics);
            if(memoryPressure)ticket.reduceMemory();
            if(!faults.natureAllowed())ticket.disableNature();
            inFlight=ticket;
            new Thread(()->{
                Loaded result=null;
                boolean posted=false;
                try{
                    result=load(requested,requestedSeason,ticket);
                    final Loaded prepared=result;
                    try{
                        String timing=ticket.timingSummary(prepared!=null);
                        if(timing!=null)android.util.Log.i("MyTvPhotoLoad",requested.file+" "+requestedSeason.name()+" "+(weak?"Lite":"Full")+" "+timing);
                    }catch(RuntimeException|OutOfMemoryError ignored){}
                    posted=main.post(()->{
                        try{
                            busy=false;inFlight=null;inFlightLease=null;
                            if(!ticket.cancelled()&&token==generation&&wanted==requested&&visible){
                                if(prepared!=null){
                                    if(memoryPressure||ticket.natureSuppressed()||!faults.natureAllowed())prepared.dropNature(true);
                                    loaded=prepared;redraw.run();
                                }
                            }else{
                                if(prepared!=null)prepared.discard();
                                if(token==generation&&wanted==requested)attempted=false;
                            }
                        }finally{
                            lease.close();
                        }
                        request();
                    });
                }catch(RuntimeException|OutOfMemoryError unavailable){
                    // A rejected/failed post must not permanently occupy the process slot.
                }finally{
                    if(!posted){
                        try{if(result!=null)result.discard();}
                        catch(RuntimeException|OutOfMemoryError ignored){}
                        finally{lease.close();}
                    }
                }
            },"mytv-photo-landscape").start();
        }catch(RuntimeException|OutOfMemoryError unavailable){
            inFlight=null;inFlightLease=null;busy=false;lease.close();
            // Do not retry in a tight loop if a worker cannot start.
        }
    }
    // The deformation masks are calibrated to these exact masters, not arbitrary photographs.
    private String expectedDigest(Profile profile){
        switch(profile){
            case AURORA:return weak?"72b1e7be6912d4180ab00669848ab161df2dbaab7855804e047b3d0d42e6c735":
                "d42fe8b7a996fde8d31fcf763468c7439bb675005f6a16bd7f2dc84fbe4b638e";
            case SPACE:return weak?"8fb0c5e187edd738ad92440b026debf6c93516bd1c1f5aa526b5d12843d9d23f":
                "221be38acc6b781c439b62aff6a1835b3d1440884deb5d2bfb3686455f4d102f";
            case ABSTRACT:return weak?"655fd693004d35d2c010d377bf1c3b0c095a193ba3b796287ee3302f98f2a295":
                "8233e42e9020c2eb338cd75a0847cd30e3d3cce82d4070ca6e426c2a91d68d36";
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
    private byte[] registeredV2Bytes(File directory,Profile profile,boolean bundled)throws java.security.NoSuchAlgorithmException{
        String relative="photo-registered-v2/"+(weak?"lite":"full");
        String expected;
        if(profile==Profile.LAKE)expected=weak?"bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24":
            "f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a";
        else if(profile==Profile.CITY)expected=weak?"0cbdc22a35990a943d851987b5a34f21a6c7c5c8cce4dcba567e8b8cf57ca834":
            "3fdc7182a3f7694a226d2564fb958d2813c2a8128647420e31609ba1b311b3a4";
        else if(profile==Profile.COAST)expected=weak?"dc23e34a728c6715cd21d07141c92ed3d1b380a5ac46e0f908e9451115788c3b":
            "4dfed7680512efc9ad2d261070d554690bfae07dcf50d85e9573b4f70c4a3cde";
        else if(profile==Profile.AURORA)expected=weak?"aece6a59e49721120cc6bb76f47cf9091867e10ed602fcce442a21be15c2eb85":
            "ee22a7bb24ee1e0243f8519ccc845b7ad8b1a12ac0150c0b51fae43e43cbb912";
        else if(profile==Profile.SPACE)expected=weak?"c4bfb45cda4642ec6cc4732ca0c792a4a4229c59bd093eae61b31caa4f52a850":
            "a2fef387b5dc5547b1862c529bd93bd999309cdebbf54b15644ac002706886fa";
        else if(profile==Profile.ABSTRACT)expected=weak?"ad2d620c2a7f0ee63ee68c0b3431cc0eca07e32dc3b62576538f4568fff05efb":
            "e7c2fcf37f1be8173d34b7a42034ae86cd00d2ee769c99926225a003f6c7d25d";
        else if(profile==Profile.FIREPLACE)expected=weak?"91f46be93eed23b20b62d8fd53c1feb96dd478ac347e29007590fbf1465cf57f":
            "012f5ee2b9184b5543fb440ebb7ecd06eab9924225699c8647b7ea01256e0ab5";
        else if(profile==Profile.AQUARIUM)expected=weak?"600421bd82bb43a9bfb33abf57fd54a8ecc5d4d9b01aeb5e1d11f90f3b8f83f6":
            "30af5e8c64e803da265ac1f1ebc714311cb8df534a0a323a522508d65c717d10";
        else if(profile==Profile.WINDOW)expected=weak?"93a987e8bf25057f60f4536c818fad5879afcd09c1f0902d95c82115b1f84b76":
            "267634e4419a2a66052522f23fe83f606d7118105da00e1576af3e642e248d2f";
        else return null;
        byte[] data=readPhoto(directory,relative,profile.file+".webp",LIMIT,bundled);
        return data!=null&&expected.equals(sha256(data))?data:null;
    }
    private Loaded load(Profile profile,LandscapeSeason season,PhotoLoadTicket ticket){
        try{
            ticket.check();
            File directory=null;
            try{directory=Config.dir(context);}catch(RuntimeException unavailable){}
            if(profile.domestic()){
                Loaded local=loadDomestic(directory,profile,season,false,ticket);
                if(local!=null)return local;
                ticket.check();
                return loadDomestic(directory,profile,season,true,ticket);
            }
            byte[] data=null;
            boolean registeredV2;
            String digest;
            long masterStart=ticket.startStage();
            try{
            if(profile==Profile.LAKE||profile==Profile.CITY||profile==Profile.COAST||profile==Profile.AURORA||profile==Profile.SPACE||profile==Profile.ABSTRACT){
                data=registeredV2Bytes(directory,profile,false);
                ticket.check();
                if(data==null)data=registeredV2Bytes(directory,profile,true);
                ticket.check();
            }
            registeredV2=data!=null;
            if(!registeredV2){
            if(directory==null)return null;
            String relative="photo-pilot/"+(weak?"lite/":"full/")+profile.file+".webp";
            File file=new File(directory,relative);
            File expected=new File(directory.getCanonicalFile(),relative);
            if(!file.getCanonicalFile().equals(expected)||!file.isFile()
                    ||file.length()<=0||file.length()>LIMIT)return null;
            try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;
                while((n=in.read(buffer))!=-1){
                    ticket.check();
                    if(out.size()+n>LIMIT)return null;
                    out.write(buffer,0,n);
                }
                data=out.toByteArray();
            }
            }
            ticket.check();
            digest=sha256(data);
            if(!registeredV2&&!expectedDigest(profile).equals(digest))return null;
            }finally{ticket.finishStage(PhotoLoadTiming.Stage.MASTER,masterStart);}
            Bitmap decoded;
            long decodeStart=ticket.startStage();
            try{
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(data,0,data.length,options);
            int w=weak?960:1600,h=weak?540:900;
            if(options.outWidth!=w||options.outHeight!=h||!"image/webp".equals(options.outMimeType))return null;
            options.inJustDecodeBounds=false;
            options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            options.inMutable=PhotoSeasonPixels.supports(profile.file)&&season!=LandscapeSeason.NEUTRAL;
            options.inPreferredColorSpace=android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB);
            decoded=BitmapFactory.decodeByteArray(data,0,data.length,options);
            }finally{ticket.finishStage(PhotoLoadTiming.Stage.DECODE,decodeStart);}
            if(decoded==null)return null;
            Bitmap[] lights=null;
            PhotoNatureLayers nature=null;
            boolean complete=false;
            try{
                ticket.check();
                if(profile.light==null){
                    decoded=applySeason(directory,profile,season,decoded,digest,data,ticket);
                    if(decoded==null)return null;
                    ticket.check();
                    nature=loadNature(directory,profile,digest,ticket);
                }else{
                    long detailStart=ticket.startStage();
                    try{lights=lightLayers(decoded,profile.light,ticket,registeredV2);}
                    finally{ticket.finishStage(PhotoLoadTiming.Stage.OTHER_DETAIL,detailStart);}
                }
                ticket.check();
                Loaded result=new Loaded(decoded,lights,null,nature,registeredV2);
                complete=true;return result;
            }finally{
                if(!complete){
                    if(decoded!=null&&!decoded.isRecycled())decoded.recycle();
                    if(lights!=null)for(Bitmap layer:lights)if(layer!=null)layer.recycle();
                    if(nature!=null)nature.discard();
                }
            }
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    // Try the complete local scene first, then the complete packaged scene; never mix aquarium sprites.
    private Loaded loadDomestic(File directory,Profile profile,LandscapeSeason season,boolean bundled,PhotoLoadTicket ticket){
        String relative="photo-domestic-test/"+(weak?"lite":"full");
        Bitmap base=null;
        Bitmap[] sprites=null;
        PhotoNatureLayers nature=null;
        boolean complete=false;
        try{
            ticket.check();
            byte[] master;
            boolean registeredDomestic;
            long masterStart=ticket.startStage();
            try{
                master=registeredV2Bytes(directory,profile,bundled);
                registeredDomestic=master!=null;
                if(master==null)master=readPhoto(directory,relative,profile.file+".webp",LIMIT,bundled);
                ticket.check();
            }finally{ticket.finishStage(PhotoLoadTiming.Stage.MASTER,masterStart);}
            long decodeStart=ticket.startStage();
            try{base=decodeDomestic(master,weak?960:1600,weak?540:900,false,
                profile==Profile.WINDOW&&season!=LandscapeSeason.NEUTRAL);}
            finally{ticket.finishStage(PhotoLoadTiming.Stage.DECODE,decodeStart);}
            if(base==null)return null;
            if(profile==Profile.WINDOW){
                base=applySeason(directory,profile,season,base,sha256(master),master,ticket);
                if(base==null)return null;
            }
            if(profile==Profile.AQUARIUM){
                long detailStart=ticket.startStage();
                try{
                sprites=new Bitmap[registeredDomestic?5:4];
                // New fish are one optional set. Never mix individual new and old fish.
                boolean newFish=registeredDomestic&&loadRegisteredFish(directory,bundled,ticket,sprites);
                if(!newFish)for(int i=0;i<3;i++){
                    ticket.check();
                    sprites[i]=decodeDomestic(readPhoto(directory,relative,"fish-"+(i+1)+".webp",256*1024,bundled),
                        weak?128:256,weak?64:128,true);
                    if(sprites[i]==null)return null;
                }
                ticket.check();
                sprites[3]=decodeDomestic(readPhoto(directory,relative,"plant.webp",256*1024,bundled),
                    weak?64:128,weak?128:256,true);
                if(sprites[3]==null)return null;
                if(registeredDomestic)sprites[4]=loadRegisteredPlant(directory,bundled,ticket);
                }finally{ticket.finishStage(PhotoLoadTiming.Stage.OTHER_DETAIL,detailStart);}
            }
            ticket.check();
            if(profile==Profile.WINDOW)nature=loadNature(directory,profile,sha256(master),ticket);
            ticket.check();
            Loaded result=new Loaded(base,null,sprites,nature,registeredDomestic);
            complete=true;return result;
        }catch(Exception|OutOfMemoryError unavailable){return null;}
        finally{
            if(!complete){
                if(base!=null&&!base.isRecycled())base.recycle();
                if(sprites!=null)for(Bitmap sprite:sprites)if(sprite!=null)sprite.recycle();
                if(nature!=null)nature.discard();
            }
        }
    }
    private Bitmap loadRegisteredPlant(File directory,boolean bundled,PhotoLoadTicket ticket){
        Bitmap result=null;
        boolean complete=false;
        try{
            ticket.check();
            String relative="photo-registered-v2/"+(weak?"lite":"full");
            byte[] data=readPhoto(directory,relative,"plant-grass.webp",256*1024,bundled);
            if(!RegisteredPlantAssets.accepts(weak,data))return null;
            result=decodeDomestic(data,weak?64:128,weak?128:256,true);
            ticket.check();
            complete=true;
            return result;
        }catch(RuntimeException|OutOfMemoryError unavailable){
            ticket.check();
            return null;
        }finally{
            if(!complete&&result!=null)result.recycle();
        }
    }
    private boolean loadRegisteredFish(File directory,boolean bundled,PhotoLoadTicket ticket,Bitmap[] sprites){
        boolean complete=false;
        try{
            String relative="photo-registered-v2/"+(weak?"lite":"full");
            for(int i=0;i<3;i++){
                ticket.check();
                byte[] data=readPhoto(directory,relative,"fish-"+(i+1)+".webp",256*1024,bundled);
                if(!RegisteredFishAssets.accepts(weak,i,data))return false;
                sprites[i]=decodeDomestic(data,weak?128:256,weak?64:128,true);
                if(sprites[i]==null)return false;
            }
            ticket.check();
            complete=true;
            return true;
        }catch(RuntimeException|OutOfMemoryError unavailable){
            ticket.check();
            return false;
        }finally{
            if(!complete)for(int i=0;i<3;i++){
                if(sprites[i]!=null){sprites[i].recycle();sprites[i]=null;}
            }
        }
    }
    private byte[] readPhoto(File directory,String relative,String name,int limit,boolean bundled){
        if(bundled)return PhotoDomesticAssets.readSource(n->context.getAssets().open("mytv-photo/"+relative+"/"+n),name,limit);
        if(directory==null)return null;
        try{
            File root=new File(directory,relative);
            if(!root.getCanonicalFile().equals(new File(directory.getCanonicalFile(),relative)))return null;
            return PhotoDomesticAssets.read(root,name,limit);
        }catch(Exception|OutOfMemoryError unavailable){return null;}
    }
    private Bitmap decodeMask(File directory,String relative,String name,int w,int h,int limit){
        Bitmap mask=decodeDomestic(readPhoto(directory,relative,name,limit,false),w,h,false);
        return mask!=null?mask:decodeDomestic(readPhoto(directory,relative,name,limit,true),w,h,false);
    }
    private Bitmap decodeDomestic(byte[] data,int w,int h,boolean sprite){
        return decodeDomestic(data,w,h,sprite,false);
    }
    private Bitmap decodeDomestic(byte[] data,int w,int h,boolean sprite,boolean mutable){
        if(data==null)return null;
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,options);
        if(options.outWidth!=w||options.outHeight!=h||!"image/webp".equals(options.outMimeType))return null;
        options.inJustDecodeBounds=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        options.inMutable=mutable;
        options.inPreferredColorSpace=android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB);
        Bitmap bitmap=BitmapFactory.decodeByteArray(data,0,data.length,options);
        if(bitmap!=null&&sprite&&(!bitmap.hasAlpha()||(bitmap.getPixel(0,0)>>>24)>16
                ||(bitmap.getPixel(w-1,0)>>>24)>16||(bitmap.getPixel(0,h-1)>>>24)>16
                ||(bitmap.getPixel(w-1,h-1)>>>24)>16)){
            bitmap.recycle();return null;
        }
        return bitmap;
    }
    // Local masks bind to the exact encoded master, and are never inferred from an unrelated image.
    private Bitmap applySeason(File directory,Profile profile,LandscapeSeason season,Bitmap base,String digest,byte[] master,PhotoLoadTicket ticket){
        // The freshly decoded master belongs exclusively to this worker until publication.
        if(season==LandscapeSeason.NEUTRAL||!PhotoSeasonPixels.supports(profile.file)||!base.isMutable())return base;
        int w=base.getWidth(),h=base.getHeight();
        final Bitmap mask;
        long maskStart=ticket.startStage();
        try{
            String relative="photo-season-test/"+(weak?"lite":"full");
            mask=decodeMask(directory,relative,profile.file+"-"+digest+"-mask.webp",w,h,LIMIT);
        }catch(RuntimeException|OutOfMemoryError unavailable){return base;}
        finally{ticket.finishStage(PhotoLoadTiming.Stage.MASK,maskStart);}
        if(mask==null)return base;
        Bitmap patch=null;
        try{
            ticket.check();
            // The authored layer is optional and tied to the exact encoded master and season.
            long patchStart=ticket.startStage();
            try{
                String relative="photo-season-layer/"+(weak?"lite":"full");
                patch=decodeMask(directory,relative,profile.file+"-"+digest+"-"+season.name().toLowerCase(java.util.Locale.ROOT)+".webp",w,h,LIMIT);
            }catch(RuntimeException|OutOfMemoryError unavailable){}
            finally{ticket.finishStage(PhotoLoadTiming.Stage.PATCH,patchStart);}
            final Bitmap layer=patch;
            long gradeStart=ticket.startStage();
            try{return PhotoGradeTransaction.apply(base,
                frame->{
                    if(layer==null)gradeSeason(frame,mask,profile,season,ticket);
                    else blendSeasonLayer(frame,mask,layer,profile,season,digest,ticket);
                },
                partial->{ticket.recordGradeRecovery();partial.recycle();mask.recycle();if(layer!=null)layer.recycle();},
                ()->ticket.cancelled()?null:decodeDomestic(master,w,h,false));}
            finally{ticket.finishStage(PhotoLoadTiming.Stage.GRADE,gradeStart);}
        }catch(java.util.concurrent.CancellationException cancelled){
            base.recycle();return null;
        }finally{
            if(patch!=null&&!patch.isRecycled())patch.recycle();
            if(!mask.isRecycled())mask.recycle();
        }
    }
    private void blendSeasonLayer(Bitmap frame,Bitmap mask,Bitmap layer,Profile profile,LandscapeSeason season,String digest,PhotoLoadTicket ticket){
        int w=frame.getWidth(),h=frame.getHeight(),capacity=w*Math.min(8,h);
        int[] pixels=new int[capacity],weights=new int[capacity],overlay=new int[capacity];
        PhotoSeasonBand compositor=new PhotoSeasonBand(profile.file,season.ordinal(),w,h,digest);
        for(int y=0;y<h;y+=8){
            ticket.check();
            int rows=Math.min(8,h-y);
            frame.getPixels(pixels,0,w,0,y,w,rows);
            mask.getPixels(weights,0,w,0,y,w,rows);
            layer.getPixels(overlay,0,w,0,y,w,rows);
            compositor.blend(pixels,weights,overlay,y,rows);
            frame.setPixels(pixels,0,w,0,y,w,rows);
        }
        ticket.recordBackend(PhotoBackendStats.Kind.AUTHORED,(h+7)/8,0,false);
    }
    private void gradeSeason(Bitmap frame,Bitmap mask,Profile profile,LandscapeSeason season,PhotoLoadTicket ticket){
        int w=frame.getWidth(),h=frame.getHeight();
        boolean experimental=!weak&&!ticket.memoryReduced()&&context.getResources().getBoolean(R.bool.season_native_experiment);
        SeasonNative.Session session=new SeasonNative.Session(profile.file,season.ordinal(),w,h,experimental);
        int[] row=new int[session.capacity()],weights=new int[row.length];
        long started=experimental?android.os.SystemClock.elapsedRealtimeNanos():0;
        int nativeBands=0,totalBands=0;
        for(int y=0;y<h;y+=SeasonNative.BAND){
            ticket.check();
            int rows=Math.min(SeasonNative.BAND,h-y);
            frame.getPixels(row,0,w,0,y,w,rows);mask.getPixels(weights,0,w,0,y,w,rows);
            if(session.grade(row,weights,y,rows))nativeBands++;
            totalBands++;
            frame.setPixels(row,0,w,0,y,w,rows);
        }
        ticket.recordBackend(PhotoBackendStats.Kind.PROCEDURAL,totalBands,nativeBands,experimental);
        if(experimental)android.util.Log.i("MyTvSeasonNative","bands="+nativeBands+"/"+totalBands+
            " elapsedMs="+(android.os.SystemClock.elapsedRealtimeNanos()-started)/1_000_000L);
    }
    private PhotoNatureLayers loadNature(File directory,Profile profile,String digest,PhotoLoadTicket ticket){
        if(!PhotoSeasonPixels.supports(profile.file)||ticket.natureSuppressed())return null;
        Bitmap mask=null;
        long natureStart=ticket.startStage();
        try{
            ticket.checkOptional();
            String relative="photo-nature-test/"+(weak?"lite":"full");
            mask=decodeMask(directory,relative,profile.file+"-"+digest+"-nature.webp",
                weak?160:320,weak?90:180,256*1024);
            return mask==null?null:PhotoNatureLayers.create(mask,weak,!weak&&context.getResources().getBoolean(R.bool.season_native_experiment),ticket);
        }catch(Exception|OutOfMemoryError unavailable){return null;}
        finally{if(mask!=null)mask.recycle();ticket.finishStage(PhotoLoadTiming.Stage.NATURE,natureStart);}
    }
    void drawNature(Canvas c,float aspect,float phase,float cloud,float night,float wind,LandscapeSeason season){
        drawNature(c,aspect,phase,cloud,night,wind,season,0);
    }
    void drawNature(Canvas c,float aspect,float phase,float cloud,float night,float wind,LandscapeSeason season,int sunAlpha){
        drawNature(c,aspect,phase,cloud,night,wind,season,sunAlpha,weak?2:0);
    }
    void drawNature(Canvas c,float aspect,float phase,float cloud,float night,float wind,LandscapeSeason season,int sunAlpha,int tier){
        if(!AmbientPhotoDetail.nature(tier)||!faults.natureAllowed()||loaded==null||loaded.nature==null||Math.abs(aspect-ASPECT)>=.015f)return;
        int depth=c.getSaveCount();
        try{loaded.nature.draw(c,phase,aspect,cloud,night,wind,season,sunAlpha,weak,tier);}
        catch(RuntimeException|OutOfMemoryError failure){
            c.restoreToCount(depth);
            if(faults.failNature()){
                // Stop optional preparation as well as drawing; keep the essential photo.
                if(inFlight!=null)inFlight.disableNature();
                if(loaded!=null)loaded.dropNature(false);
                AmbientFaultReporter.report(context,AmbientFaultHistory.Component.PHOTO_NATURE,failure);
                android.util.Log.w("MyTvAmbientSafe","Photo nature disabled: "+failure.getClass().getSimpleName());
            }
        }
    }
    boolean registeredV2(){return (wanted==Profile.LAKE||wanted==Profile.CITY||wanted==Profile.COAST)&&loaded!=null&&loaded.registeredV2;}
    boolean registeredFirebox(){return wanted==Profile.FIREPLACE&&loaded!=null&&loaded.registeredV2;}
    boolean registeredAquarium(){return wanted==Profile.AQUARIUM&&loaded!=null&&loaded.registeredV2;}
    Bitmap[] aquariumSprites(){
        return wanted==Profile.AQUARIUM&&loaded!=null?loaded.sprites:null;
    }
    Bitmap windowBase(){
        return wanted==Profile.WINDOW&&loaded!=null?loaded.base:null;
    }
    // Build small color-selective light overlays once, on the same decode worker.
    private Bitmap[] lightLayers(Bitmap source,PhotoLightMotion.Kind kind,PhotoLoadTicket ticket,boolean registeredV2){
        int w=weak?160:320,h=weak?90:180;
        Bitmap sample=null;
        Bitmap[] result=new Bitmap[2];
        boolean complete=false;
        try{
            sample=Bitmap.createScaledBitmap(source,w,h,true);
            int[] pixels=new int[w*h],layer=new int[w*h];
            sample.getPixels(pixels,0,w,0,0,w,h);
            for(int band=0;band<2;band++){
                ticket.check();
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int k=y*w+x;
                    layer[k]=PhotoLightMotion.pixel(kind,pixels[k],(x+.5f)/w,(y+.5f)/h,band,registeredV2);
                }
                result[band]=Bitmap.createBitmap(layer,w,h,Bitmap.Config.ARGB_8888);
            }
            complete=true;return result;
        }finally{
            if(sample!=null&&sample!=source)sample.recycle();
            if(!complete)for(Bitmap b:result)if(b!=null)b.recycle();
        }
    }
    boolean draw(LiveSceneOptions.Scene scene,Canvas c,float aspect,float phase,float strength){
        if(!faults.baseAllowed()||loaded==null||wanted==null||profile(scene)!=wanted)return false;
        int depth=c.getSaveCount();
        try{return drawRegistered(scene,c,aspect,phase,strength);}
        catch(RuntimeException|OutOfMemoryError failure){
            c.restoreToCount(depth);
            if(faults.failBase()){
                AmbientFaultReporter.report(context,AmbientFaultHistory.Component.PHOTO_BASE,failure);
                clear(); // invalidate worker generation, drop references, never recycle displayed bitmaps.
                android.util.Log.w("MyTvAmbientSafe","Photo renderer disabled: "+failure.getClass().getSimpleName());
            }
            return false; // caller draws the existing procedural background.
        }
    }
    private boolean drawRegistered(LiveSceneOptions.Scene scene,Canvas c,float aspect,float phase,float strength){
        // The domestic overlays share the master coordinates; do not misregister them by cropping.
        if(wanted.domestic()&&Math.abs(aspect-ASPECT)>.015f)return false;
        int save=c.save();
        // Keep the 16:9 master geometry; center crop only to cover a non-16:9 display.
        float sx=Math.max(1,ASPECT/aspect),sy=Math.max(1,aspect/ASPECT);
        c.clipRect(0,0,1,1);
        c.translate((1-sx)/2,(1-sy)/2);c.scale(sx,sy);
        paint.setAlpha(255);
        if(wanted.domestic()){
            if(wanted==Profile.FIREPLACE&&loaded.registeredV2&&strength>0){
                FirePhotoMotion.mesh(vertices,columns,rows,phase,strength);
                c.drawBitmapMesh(loaded.base,columns,rows,vertices,0,null,0,paint);
            }else c.drawBitmap(loaded.base,null,unitRect,paint);
            if(wanted==Profile.FIREPLACE&&!loaded.registeredV2&&!weak&&strength>0){
                int heat=c.save();c.clipRect(0,0,1,.75f);
                DomesticMotion.heatMesh(vertices,columns,rows,phase,strength);
                c.drawBitmapMesh(loaded.base,columns,rows,vertices,0,null,0,paint);
                c.restoreToCount(heat);
            }
        }else if(wanted.water!=null){
            if(strength>0){
                PhotoWaterMotion.mesh(wanted.water,vertices,columns,rows,phase,strength,loaded.registeredV2);
                c.drawBitmapMesh(loaded.base,columns,rows,vertices,0,null,0,paint);
            }else c.drawBitmap(loaded.base,null,unitRect,paint);
        }else{
            c.drawBitmap(loaded.base,null,unitRect,paint);
            for(int band=0;band<2;band++){
                int alpha=PhotoLightMotion.alpha(wanted.light,band,phase,strength);
                if(alpha==0)continue;
                paint.setAlpha(alpha);
                c.drawBitmap(loaded.lights[band],null,unitRect,paint);
            }
            paint.setAlpha(255);
        }
        c.restoreToCount(save);
        return true;
    }
}
