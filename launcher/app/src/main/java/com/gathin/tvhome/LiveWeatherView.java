package com.gathin.tvhome;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.os.PowerManager;
import android.view.View;
import android.view.Display;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import java.time.LocalTime;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Random;

/** Local procedural sky/water scene; no media or network activity in draw. */
final class LiveWeatherView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean weak;
    private final AmbientAdaptiveQuality quality;
    private final AmbientSafety safety=new AmbientSafety();
    private final ActivityManager activityManager;
    private final ActivityManager.MemoryInfo memoryInfo;
    private final PowerManager powerManager;
    private int thermalStatus=-1;
    private long availableKiB=-1;
    private boolean powerSave,lowMemory;
    private LandscapeLayers landscape;
    private ScenicBackdrops backdrops;
    private WaterAtmosphere atmosphere;
    private final PhotoLandscapePilot photoLandscape;
    private ArtisticScenes artistic;
    private GpuAbstractEffect.Backend gpuAbstract,gpuAurora;
    private boolean gpuAbstractAttempted,gpuAuroraAttempted,gpuUsed,benchmarkGpuUsed;
    private boolean gpuAllowed=true;
    private AmbientFrameStats benchmark;
    private AmbientDiagnostics diagnostics;
    private int benchmarkScheduledPeriod;
    private boolean benchmarkPhotoUsed;
    private final long totalRamMiB;
    private IndoorScenes indoor;
    private AquariumScene aquarium;
    private LiveSceneOptions.Scene selectedScene=LiveSceneOptions.Scene.LAKE;
    private LiveSceneOptions.Scene explicitScene;
    private final SceneFade sceneFade=new SceneFade();
    private SceneState requestedState;
    private static final class SceneState {
        final LiveSceneOptions.Scene scene;
        final LandscapeSeason season;
        final WeatherMotion.Target target;
        SceneState(LiveSceneOptions.Scene scene,LandscapeSeason season,WeatherMotion.Target target){
            this.scene=scene;this.season=season;this.target=target;
        }
    }
    private LandscapeSeason season=LandscapeSeason.NEUTRAL;
    private float landscapePhase;
    private final float[] px,py,speed,rainX,rainY,snowX,snowY,cloudX,fogX;
    private final float[] snowAppearance=new float[3];
    private Shader daySky,greySky,nightSky;
    private boolean active,initialized,motionEnabled=true;
    private boolean lifecycleKnown,lastLifecycleRunning;
    private final ScenePlayback.Session rotation=new ScenePlayback.Session(new Random());
    private String previousPlayback=ScenePlayback.FIXED;
    private int homeShade;
    private long lastFrame;
    private float cloud,rain,snow,fog,night,wind;
    private WeatherMotion.Target target=WeatherMotion.target(-1,-1,Double.NaN,Double.NaN,Double.NaN,
        Double.NaN,Double.NaN,Double.NaN,false);
    private DisplayManager displayManager;
    private final DisplayManager.DisplayListener displayListener=new DisplayManager.DisplayListener(){
        @Override public void onDisplayAdded(int id){displayChanged(id);}
        @Override public void onDisplayRemoved(int id){displayChanged(id);}
        @Override public void onDisplayChanged(int id){displayChanged(id);}
    };
    private void displayChanged(int id){
        Display display=getDisplay();
        if(display==null||display.getDisplayId()==id)sync();
    }
    private final Runnable frame=()->{if(running()&&motionEnabled&&!safety.staticOnly())invalidate();};
    private final Runnable idleTrim=()->{if(!running())trimInactiveScenes();};
    private final Runnable qualityTick=new Runnable(){
        @Override public void run(){
            if(!running()||safety.staticOnly())return;
            int before=quality.tier();
            sampleConditions();
            if(!motionEnabled&&before!=quality.tier())invalidate();
            postDelayed(this,AmbientWorkloadPolicy.pollMs(motionEnabled,benchmark!=null));
        }
    };
    private void sampleConditions(){
        if(powerManager!=null){
            try{thermalStatus=powerManager.getCurrentThermalStatus();}catch(RuntimeException ignored){thermalStatus=-1;}
            try{powerSave=powerManager.isPowerSaveMode();}catch(RuntimeException ignored){}
        }
        if(activityManager!=null){
            try{activityManager.getMemoryInfo(memoryInfo);lowMemory=memoryInfo.lowMemory;availableKiB=memoryInfo.availMem/1024L;}
            catch(RuntimeException ignored){availableKiB=-1;}
        }
        quality.conditions(thermalStatus,powerSave,lowMemory);
        photoLandscape.setMemoryPressure(lowMemory);
        if(lowMemory)trimRendererCache(false);
        sampleBenchmarkMemory();
    }
    private void sampleBenchmarkMemory(){
        if(diagnostics==null)return;
        Runtime runtime=Runtime.getRuntime();
        long nativeKiB=-1;
        try{nativeKiB=android.os.Debug.getNativeHeapAllocatedSize()/1024L;}catch(RuntimeException ignored){}
        diagnostics.memory((runtime.totalMemory()-runtime.freeMemory())/1024L,nativeKiB,
            availableKiB,thermalStatus,powerSave,lowMemory);
    }
    private final Runnable weatherTick=new Runnable(){
        @Override public void run(){
            if(!running()||safety.staticOnly())return;
            if(pollWeather())invalidate();
            if(!safety.staticOnly()&&running())postDelayed(this,60_000L);
        }
    };
    LiveWeatherView(Context context){
        super(context);
        activityManager=context.getSystemService(ActivityManager.class);
        memoryInfo=new ActivityManager.MemoryInfo();
        powerManager=context.getSystemService(PowerManager.class);
        if(activityManager!=null)activityManager.getMemoryInfo(memoryInfo);
        totalRamMiB=memoryInfo.totalMem/(1024*1024L);
        String mode=PerformancePolicy.AUTO;
        try{mode=PerformanceMode.selection(context);}catch(RuntimeException malformed){}
        weak=PerformancePolicy.lite(mode,activityManager!=null&&activityManager.isLowRamDevice(),memoryInfo.totalMem);
        quality=new AmbientAdaptiveQuality(weak);
        photoLandscape=new PhotoLandscapePilot(context,weak,this::invalidate);
        int n=LiveWeatherPolicy.particles(weak);
        px=new float[n];py=new float[n];speed=new float[n];
        Random rng=new Random(731);
        for(int i=0;i<n;i++){px[i]=rng.nextFloat();py[i]=rng.nextFloat();speed[i]=0.5f+rng.nextFloat();}
        rainX=px.clone();rainY=py.clone();snowX=px.clone();snowY=py.clone();
        cloudX=px.clone();fogX=px.clone();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);setFocusable(false);
    }
    /** Existing Home memory-trim path calls only when hidden; never evict active or pending geometry. */
    void trimInactiveScenes(){
        if(running())return;
        photoLandscape.clear();
        trimRendererCache(true);
    }
    private void trimRendererCache(boolean hidden){
        LiveSceneOptions.Scene pending=requestedState==null?null:requestedState.scene;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.ART,selectedScene,pending))artistic=null;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.INDOOR,selectedScene,pending))indoor=null;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.AQUARIUM,selectedScene,pending))aquarium=null;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.LANDSCAPE,selectedScene,pending))landscape=null;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.BACKDROPS,selectedScene,pending))backdrops=null;
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.ATMOSPHERE,selectedScene,pending)){
            atmosphere=null;daySky=null;greySky=null;nightSky=null;
        }
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.ABSTRACT_GPU,selectedScene,pending)&&gpuAbstract!=null){gpuAbstract=null;gpuAbstractAttempted=false;}
        if(AmbientCachePolicy.evict(weak,lowMemory,hidden,AmbientResources.AURORA_GPU,selectedScene,pending)&&gpuAurora!=null){gpuAurora=null;gpuAuroraAttempted=false;}
    }
    void enableBenchmark(){
        AmbientBenchmark.last=null; // Do not display a stale result after an aborted test.
        benchmark=new AmbientFrameStats();diagnostics=new AmbientDiagnostics();
        photoLandscape.setLoadDiagnostics(true);
        benchmarkGpuUsed=false;benchmarkPhotoUsed=false;benchmarkScheduledPeriod=0;
        sampleConditions();
        scheduleQualityTick();
    }
    void finishBenchmark(){
        if(benchmark==null)return;
        sampleConditions();
        AmbientDiagnostics.Result session=diagnostics==null?null:diagnostics.result();
        AmbientFrameStats.Result stats=benchmark.result();
        if(stats.frames>0){
            Runtime runtime=Runtime.getRuntime();
            AmbientBenchmark.last=new AmbientBenchmark.Report(selectedScene.id,benchmarkPhotoUsed?"Photo+Canvas":benchmarkGpuUsed?"AGSL":"Canvas",weak,getWidth(),getHeight(),
                (runtime.totalMemory()-runtime.freeMemory())/(1024*1024L),totalRamMiB,stats,session);
            if(session!=null)android.util.Log.i("MyTvAmbientBench",session.summary());
        }
        benchmark=null;diagnostics=null;benchmarkScheduledPeriod=0;
        photoLandscape.setLoadDiagnostics(false);
        scheduleQualityTick();
    }
    void setScene(String id){explicitScene=LiveSceneOptions.scene(id);sync();}
    /** Detached, non-animated thumbnail; never schedules callbacks or network I/O. */
    void prepareThumbnail(String id){active=false;motionEnabled=false;explicitScene=LiveSceneOptions.scene(id);sync();readWeather();}
    void setMotionEnabled(boolean enabled){motionEnabled=enabled;sync();}
    void setHomeShade(int percent){homeShade=Math.max(0,Math.min(100,percent))*255/100;invalidate();}
    void setActive(boolean value){active=value;sync();}
    private boolean running(){
        Display display=getDisplay();
        return AmbientLifecycle.running(active,isAttachedToWindow(),getWindowVisibility()==VISIBLE,
            hasWindowFocus(),isShown(),display!=null&&display.getState()==Display.STATE_ON);
    }
    private void scheduleQualityTick(){
        removeCallbacks(qualityTick);
        if(running()&&!safety.staticOnly())postDelayed(qualityTick,AmbientWorkloadPolicy.pollMs(motionEnabled,benchmark!=null));
    }
    private void sync(){
        if(rotation==null||photoLandscape==null)return; // View constructor may dispatch a visibility callback.
        removeCallbacks(frame);removeCallbacks(weatherTick);removeCallbacks(qualityTick);removeCallbacks(idleTrim);lastFrame=0;
        quality.breakSequence();
        if(benchmark!=null)benchmark.breakSequence();
        if(diagnostics!=null)diagnostics.breakSequence();
        benchmarkScheduledPeriod=0;
        boolean visible=running();
        lifecycleKnown=true;lastLifecycleRunning=visible;
        refreshSafetyPreference();
        if(safety.staticOnly()){stopEffects();invalidate();return;}
        rotation.visibility(visible,SystemClock.uptimeMillis());
        if(visible){
            sampleConditions();readWeather();
            if(safety.staticOnly()){invalidate();return;}
            photoLandscape.update(selectedScene,true,season);invalidate();
            postDelayed(weatherTick,60_000L);scheduleQualityTick();
        }else{
            photoLandscape.update(selectedScene,false,season);
            if(isAttachedToWindow())postDelayed(idleTrim,15_000L);
        }
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        displayManager=getContext().getSystemService(DisplayManager.class);
        if(displayManager!=null)displayManager.registerDisplayListener(displayListener,new Handler(Looper.getMainLooper()));
        sync();
    }
    @Override protected void onDetachedFromWindow(){
        if(displayManager!=null){displayManager.unregisterDisplayListener(displayListener);displayManager=null;}
        rotation.visibility(false,SystemClock.uptimeMillis());
        photoLandscape.clear();
        removeCallbacks(frame);removeCallbacks(weatherTick);removeCallbacks(qualityTick);removeCallbacks(idleTrim);
        lastFrame=0;quality.breakSequence();
        if(benchmark!=null)benchmark.breakSequence();
        if(diagnostics!=null)diagnostics.breakSequence();
        benchmarkScheduledPeriod=0;lifecycleKnown=false;super.onDetachedFromWindow();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);sync();}
    private void syncVisibility(){
        if(rotation==null||photoLandscape==null)return;
        if(AmbientRefreshPolicy.visibilityChanged(lifecycleKnown,lastLifecycleRunning,running()))sync();
    }
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);syncVisibility();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);syncVisibility();}
    private void refreshSafetyPreference(){
        try{
            safety.manual(getContext().getSharedPreferences(Config.SETTINGS_NAME,Context.MODE_PRIVATE)
                .getBoolean(AmbientSafety.KEY,false));
        }catch(RuntimeException malformed){safety.manual(true);}
    }
    private void stopEffects(){
        removeCallbacks(frame);removeCallbacks(weatherTick);removeCallbacks(qualityTick);removeCallbacks(idleTrim);
        lastFrame=0;benchmarkScheduledPeriod=0;quality.breakSequence();
        rotation.visibility(false,SystemClock.uptimeMillis());
        photoLandscape.clear();gpuAbstract=null;gpuAurora=null;
        gpuAbstractAttempted=false;gpuAuroraAttempted=false;
        artistic=null;indoor=null;aquarium=null;initialized=false;
        landscape=null;backdrops=null;atmosphere=null;daySky=null;greySky=null;nightSky=null;
        if(benchmark!=null)benchmark.breakSequence();
        if(diagnostics!=null)diagnostics.breakSequence();
    }
    private void failEffects(Throwable failure){
        if(!safety.fail())return;
        stopEffects();
        AmbientFaultReporter.report(getContext(),AmbientFaultHistory.Component.SCENE,failure);
        // One local line only: no user paths, credentials, or stack dump.
        android.util.Log.w("MyTvAmbientSafe","Scene renderer stopped: "+failure.getClass().getSimpleName());
    }
    private boolean pollWeather(){
        boolean ready=initialized;
        LiveSceneOptions.Scene oldScene=selectedScene;
        LandscapeSeason oldSeason=season;
        WeatherMotion.Target oldTarget=target;
        GpuAbstractEffect.Backend oldAbstract=gpuAbstract,oldAurora=gpuAurora;
        float oldFade=sceneFade.opacity();
        readWeather();
        return AmbientRefreshPolicy.redraw(motionEnabled,ready,initialized,oldScene!=selectedScene,
            oldSeason!=season,oldAbstract!=gpuAbstract||oldAurora!=gpuAurora,
            oldFade!=sceneFade.opacity(),oldTarget,target);
    }
    private void readWeather(){
        refreshSafetyPreference();
        if(safety.staticOnly()){stopEffects();return;}
        try{readWeatherUnchecked();}
        catch(RuntimeException|OutOfMemoryError failure){failEffects(failure);}
    }
    private void readWeatherUnchecked(){
        android.content.SharedPreferences prefs=getContext().getSharedPreferences(Config.SETTINGS_NAME,Context.MODE_PRIVATE);
        LiveSceneOptions.Scene fallback=explicitScene!=null?explicitScene:LiveSceneOptions.scene(prefs.getString(LiveSceneOptions.SCENE,null));
        String mode=explicitScene==null?prefs.getString(ScenePlayback.MODE,ScenePlayback.FIXED):ScenePlayback.FIXED;
        long uptime=SystemClock.uptimeMillis();
        if(!mode.equals(previousPlayback)){rotation.reset(uptime);previousPlayback=mode;}
        if(ScenePlayback.ROTATE.equals(mode)){
            fallback=rotation.pick(ScenePlayback.favorites(prefs.getStringSet(ScenePlayback.FAVORITES,null)),
                fallback,prefs.getInt(ScenePlayback.INTERVAL,15),uptime);
        }else if(ScenePlayback.SCHEDULE.equals(mode)){
            LocalTime time=LocalTime.now();
            boolean day=ScenePlayback.day(time.getHour()*60+time.getMinute(),
                ScenePlayback.minute(prefs.getInt(ScenePlayback.DAY_START,ScenePlayback.DEFAULT_DAY),ScenePlayback.DEFAULT_DAY),
                ScenePlayback.minute(prefs.getInt(ScenePlayback.NIGHT_START,ScenePlayback.DEFAULT_NIGHT),ScenePlayback.DEFAULT_NIGHT));
            fallback=LiveSceneOptions.scene(prefs.getString(day?ScenePlayback.DAY:ScenePlayback.NIGHT,
                day?LiveSceneOptions.Scene.LAKE.id:LiveSceneOptions.Scene.SPACE.id));
        }
        boolean automatic=explicitScene==null&&ScenePlayback.FIXED.equals(mode)&&prefs.getBoolean(LiveSceneOptions.AUTO,false);
        boolean weather=prefs.getBoolean(LiveSceneOptions.WEATHER,true);
        HomeWeather.Reading r=null;
        if(!fallback.artistic()){
            String city=HomeWeather.city(getContext());
            r=city.isEmpty()?null:HomeWeather.cached(getContext(),city);
            if(r!=null&&!city.equals(r.city))r=null;
        }
        boolean fresh=r!=null&&LiveWeatherPolicy.fresh(r.timestamp,System.currentTimeMillis());
        LiveSceneOptions.Scene next=WeatherSceneSelection.choose(fallback,automatic,weather,fresh,fresh?r.weatherCode:-1);
        // Allocate only the needed renderer families outside onDraw, before fade starts.
        prepareWeatherResources(next);
        if(next==LiveSceneOptions.Scene.AQUARIUM){
            if(aquarium==null)aquarium=new AquariumScene(weak);
        }else if(next==LiveSceneOptions.Scene.FIREPLACE||next==LiveSceneOptions.Scene.WINDOW){
            if(indoor==null)indoor=new IndoorScenes(weak);
        }else if(next.artistic()&&artistic==null)artistic=new ArtisticScenes(weak);
        gpuAllowed=prefs.getBoolean(GpuScenePolicy.KEY,true);
        if(!gpuAllowed){
            gpuAbstract=null;gpuAurora=null;gpuAbstractAttempted=false;gpuAuroraAttempted=false;
        }else if(running()&&GpuScenePolicy.enabled(android.os.Build.VERSION.SDK_INT,weak,isHardwareAccelerated(),gpuAllowed)){
            if(next==LiveSceneOptions.Scene.ABSTRACT&&!gpuAbstractAttempted){
                gpuAbstractAttempted=true;
                gpuAbstract=GpuAbstractEffect.create(weak,true);
            }else if(next==LiveSceneOptions.Scene.AURORA&&!gpuAuroraAttempted){
                gpuAuroraAttempted=true;
                gpuAurora=GpuAbstractEffect.create(weak,true,true);
            }
        }
        int hour=LocalTime.now().getHour();
        LandscapeSeason nextSeason=LandscapeSeason.at(r!=null?r.latitude:Double.NaN,
            LandscapeSeason.month(Instant.now(),r==null?null:r.timezone,ZoneId.systemDefault()));
        if(!prefs.getBoolean(LiveSceneOptions.SEASON,true))nextSeason=LandscapeSeason.NEUTRAL;
        WeatherMotion.Target nextTarget=WeatherMotion.target(fresh?r.weatherCode:-1,fresh?r.isDay:-1,
            fresh?r.cloudCover:Double.NaN,fresh?r.windSpeed:Double.NaN,fresh?r.windDirection:Double.NaN,
            fresh?r.rain:Double.NaN,fresh?r.snowfall:Double.NaN,fresh?r.showers:Double.NaN,hour<7||hour>=19);
        // Cached city coordinates remain useful even if meteorological observations are stale.
        if(r!=null&&(next==LiveSceneOptions.Scene.LAKE||next==LiveSceneOptions.Scene.CITY
                ||next==LiveSceneOptions.Scene.COAST||next==LiveSceneOptions.Scene.WINDOW)){
            float solarNight=PhotoTwilight.night(Instant.now().getEpochSecond(),r.latitude,r.longitude,nextTarget.night);
            nextTarget=new WeatherMotion.Target(nextTarget.cloud,nextTarget.rain,nextTarget.snow,
                nextTarget.fog,solarNight,nextTarget.wind);
        }
        nextTarget=LiveSceneOptions.effects(nextTarget,weather,
            prefs.getBoolean(LiveSceneOptions.DAYLIGHT,true),prefs.getBoolean(LiveSceneOptions.WIND,true));
        requestedState=new SceneState(next,nextSeason,nextTarget);
        sceneFade.request(next,AmbientResources.animateTransition(initialized,running(),motionEnabled,explicitScene!=null));
        if(sceneFade.current()==next)applyScene(requestedState);
        trimRendererCache(false);
    }
    private void prepareWeatherResources(LiveSceneOptions.Scene next){
        if(AmbientResources.keep(AmbientResources.ATMOSPHERE,next,null)&&atmosphere==null){
            daySky=gradient(0xff185b94,0xff9ec8da);
            greySky=gradient(0xff45566a,0xff98a8b4);
            nightSky=gradient(0xff06101f,0xff233547);
            atmosphere=new WaterAtmosphere(weak);
        }
        if(AmbientResources.keep(AmbientResources.LANDSCAPE,next,null)&&landscape==null)landscape=new LandscapeLayers(weak);
        if(AmbientResources.keep(AmbientResources.BACKDROPS,next,null)&&backdrops==null)backdrops=new ScenicBackdrops(weak);
    }
    private void applyScene(SceneState state){
        if(state.scene!=selectedScene){initialized=false;quality.breakSequence();}
        selectedScene=state.scene;season=state.season;target=state.target;
        trimRendererCache(false);
        photoLandscape.update(selectedScene,running(),season);
        if(!initialized||!motionEnabled){
            cloud=target.cloud;rain=target.rain;snow=target.snow;fog=target.fog;night=target.night;wind=target.wind;
            initialized=true;
        }
    }
    private static Shader gradient(int top,int bottom){return new LinearGradient(0,0,0,1,top,bottom,Shader.TileMode.CLAMP);}
    private static float wrap(float value){return value-(float)Math.floor(value);}
    private static int mix(int a,int b,float f){
        int r=Math.round(((a>>16)&255)*(1-f)+((b>>16)&255)*f);
        int g=Math.round(((a>>8)&255)*(1-f)+((b>>8)&255)*f);
        int bl=Math.round((a&255)*(1-f)+(b&255)*f);
        return 0xff000000|(r<<16)|(g<<8)|bl;
    }
    private void step(float dt){
        sceneFade.advance(dt);
        if(requestedState!=null&&sceneFade.current()!=selectedScene&&sceneFade.current()==requestedState.scene)
            applyScene(requestedState);
        landscapePhase=ArtisticScenePolicy.advance(landscapePhase,dt);
        if(selectedScene.artistic())return;
        cloud=WeatherTransition.step(WeatherTransition.Channel.CLOUD,cloud,target.cloud,dt);
        rain=WeatherTransition.step(WeatherTransition.Channel.RAIN,rain,target.rain,dt);
        snow=WeatherTransition.step(WeatherTransition.Channel.SNOW,snow,target.snow,dt);
        fog=WeatherTransition.step(WeatherTransition.Channel.FOG,fog,target.fog,dt);
        night=WeatherTransition.step(WeatherTransition.Channel.NIGHT,night,target.night,dt);
        wind=WeatherTransition.step(WeatherTransition.Channel.WIND,wind,target.wind,dt);
        for(int i=0;i<(weak?3:7);i++)cloudX[i]=wrap(cloudX[i]+dt*(0.003f+wind*0.02f)*speed[i]);
        for(int i=0;i<(weak?3:6);i++)fogX[i]=wrap(fogX[i]+dt*(0.004f+wind*0.013f)*speed[i]);
        WeatherParticleMotion.advance(px,speed,rainX,rainY,snowX,snowY,dt,landscapePhase,wind,rain>0,snow>0);
    }
    private void skyLayer(Canvas canvas,Shader shader,float opacity){
        if(!AmbientCachePolicy.drawAlpha(opacity))return;
        paint.setShader(shader);paint.setAlpha(Math.round(255*opacity));canvas.drawRect(0,0,1,1,paint);paint.setShader(null);
    }
    private void drawLandscape(Canvas canvas){
        switch(selectedScene){
            case CITY:backdrops.city(canvas,night,fog,season);break;
            case COAST:backdrops.coast(canvas,night,fog,season);break;
            default:landscape.draw(canvas,season,night,fog,wind,landscapePhase);
        }
    }
    private void drawPrecipitation(Canvas c,float aspect){
        int count=quality.detailCount(px.length);
        if(rain>0){
            paint.setColor(0xffc7e4f6);
            for(int i=0;i<count;i++){
                float depth=speed[i];
                paint.setAlpha(Math.round(Math.min(235, (75+100*depth)*rain)));
                paint.setStrokeWidth(.0007f+.00065f*depth);
                c.drawLine(rainX[i],rainY[i],rainX[i]-wind*.025f*depth,rainY[i]-.039f*depth,paint);
            }
        }
        if(snow>0){
            // Far flakes first, nearby flakes last. Same bounded particle array in both renderers.
            paint.setColor(0xffffffff);
            for(int layer=0;layer<3;layer++){
                for(int i=layer;i<count;i+=3){
                    float x=snowX[i],y=snowY[i];
                    SnowAppearance.fill(snowAppearance,i,px.length,speed[i],x,y,snow,aspect,landscapePhase);
                    int alpha=(int)snowAppearance[2];
                    if(alpha==0)continue;
                    float radius=snowAppearance[0],ry=snowAppearance[1];
                    paint.setAlpha(alpha);
                    c.drawOval(x-radius,y-ry,x+radius,y+ry,paint);
                }
            }
        }
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(safety.staticOnly()){
            canvas.drawColor(0xff101923);
            return;
        }
        int count=canvas.getSaveCount();
        try{drawScene(canvas);}
        catch(RuntimeException|OutOfMemoryError failure){
            canvas.restoreToCount(count);
            failEffects(failure);
            canvas.drawColor(0xff101923);
        }
    }
    private void drawScene(Canvas canvas){
        float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        // Before the first visible scene selection, do not initialize optional graphics in onDraw.
        if(!initialized){canvas.drawColor(0xff101923);return;}
        long now=SystemClock.uptimeMillis();
        boolean visible=running();
        boolean measure=visible&&benchmark!=null&&!benchmark.full();
        boolean sessionMeasure=visible&&motionEnabled&&diagnostics!=null;
        boolean adaptive=visible&&motionEnabled;
        long drawStart=measure||adaptive||sessionMeasure?System.nanoTime():0;
        long interval=adaptive&&lastFrame>0?now-lastFrame:0;
        gpuUsed=false;
        float dt=adaptive&&interval>0?Math.min(.25f,interval/1000f):0;
        lastFrame=adaptive?now:0;if(dt>0)step(dt);
        if(atmosphere!=null)atmosphere.setReducedDetail(quality.reduced());
        if(indoor!=null)indoor.setPressureTier(quality.tier());
        if(aquarium!=null)aquarium.setPressureTier(quality.tier());
        int saved=canvas.save();canvas.scale(w,h);
        boolean fire=selectedScene==LiveSceneOptions.Scene.FIREPLACE;
        boolean tank=selectedScene==LiveSceneOptions.Scene.AQUARIUM;
        boolean window=selectedScene==LiveSceneOptions.Scene.WINDOW;
        int shade=SceneFade.combinedAlpha(homeShade,sceneFade.opacity());
        boolean photo=false;
        if(AmbientCachePolicy.drawScene(shade)){
        boolean waterScene=selectedScene==LiveSceneOptions.Scene.LAKE||selectedScene==LiveSceneOptions.Scene.CITY||selectedScene==LiveSceneOptions.Scene.COAST;
        photo=photoLandscape.draw(selectedScene,canvas,w/h,landscapePhase,
                motionEnabled&&quality.expensive()&&(!waterScene||AmbientPhotoDetail.waterMesh(weak,quality.tier()))
                    ?(selectedScene.artistic()||fire||tank?1:Math.min(1,.35f+Math.abs(wind)*.4f+rain*.25f)):0);
        if(photo&&fire){
            if(indoor!=null)indoor.fireOverlay(canvas,landscapePhase,true,photoLandscape.registeredFirebox());
        }else if(photo&&tank){
            if(aquarium!=null)aquarium.drawPhotoOverlay(canvas,landscapePhase,w/h,photoLandscape.aquariumSprites(),photoLandscape.registeredAquarium());
        }else if(photo&&!selectedScene.artistic()){
            // Composite the two uniform grades before recording a single source-over draw.
            int photoTint=PhotoOverlayComposite.over(
                PhotoWeatherLight.tint(cloud,rain,snow,night),
                PhotoTwilight.tint(night,cloud,rain,snow,fog));
            if((photoTint>>>24)>0){
                paint.setColor(photoTint);
                canvas.drawRect(0,0,1,1,paint);
            }
            // The profile masks are in uncropped 16:9 master coordinates.
            if(Math.abs(w/h-16f/9f)<.015f){
                PhotoWaterMotion.Profile water=selectedScene==LiveSceneOptions.Scene.LAKE?PhotoWaterMotion.Profile.LAKE:
                    selectedScene==LiveSceneOptions.Scene.CITY?PhotoWaterMotion.Profile.CITY:
                    selectedScene==LiveSceneOptions.Scene.COAST?PhotoWaterMotion.Profile.COAST:null;
                if(water!=null){
                    atmosphere.photoGlints(canvas,water,landscapePhase,cloud,fog,night,wind,rain,photoLandscape.registeredV2());
                    int waterBudget=AmbientPhotoDetail.waterDetails(weak,quality.tier());
                    if(waterBudget>0)atmosphere.photoWaterDetails(canvas,water,landscapePhase,rain,wind,night,photoLandscape.registeredV2(),waterBudget);
                }
            }
            if(AmbientPhotoDetail.nature(quality.tier()))photoLandscape.drawNature(canvas,w/h,landscapePhase,cloud,night,wind,season,
                PhotoSunlight.opacity(cloud,rain,snow,fog,night,landscapePhase),quality.tier());
            atmosphere.fog(canvas,fog,night,landscapePhase);
            drawPrecipitation(canvas,w/h);
            if(window&&indoor!=null)indoor.window(canvas,landscapePhase,rain,snow,night,w/h,AmbientPhotoDetail.glassLenses(weak,quality.tier())>0?photoLandscape.windowBase():null);
        }else if(photo){
            // Artistic photo profiles have their own light animation; no terrestrial weather overlays.
        }else if(selectedScene==LiveSceneOptions.Scene.FIREPLACE&&indoor!=null){
            indoor.fireplace(canvas,landscapePhase,motionEnabled&&quality.expensive());
        }else if(selectedScene==LiveSceneOptions.Scene.AQUARIUM&&aquarium!=null){
            aquarium.draw(canvas,landscapePhase,w/h);
        }else if(selectedScene.artistic()&&artistic!=null){
            switch(selectedScene){
                case AURORA:gpuUsed=artistic.aurora(canvas,landscapePhase,w/h,gpuAurora);break;
                case SPACE:artistic.space(canvas,landscapePhase,w/h);break;
                default:
                    gpuUsed=gpuAbstract!=null&&gpuAbstract.draw(canvas,landscapePhase,w/h);
                    if(!gpuUsed)
                        artistic.abstractScene(canvas,landscapePhase);
            }
        }else{
        skyLayer(canvas,daySky,1);skyLayer(canvas,greySky,Math.max(cloud*0.8f,fog*0.75f));
        skyLayer(canvas,nightSky,night);
        atmosphere.sun(canvas,cloud,fog,night,w/h);
        if(night>0&&cloud<1){
            paint.setColor(0x99ffffff);paint.setAlpha(Math.round(153*night*(1-cloud)*(1-fog)));
            for(int i=0;i<quality.detailCount(px.length/2);i++)canvas.drawOval(px[i],py[i]*0.64f,px[i]+0.0015f,py[i]*0.64f+0.0027f,paint);
        }
        if(cloud>0){
            for(int i=0;i<quality.detailCount(weak?3:7);i++){
                float x=cloudX[i]*1.5f-.25f,y=.1f+py[i]*.38f;
                atmosphere.cloud(canvas,x,y,cloud,night,landscapePhase,i);
            }
        }
        atmosphere.waterBase(canvas,night);
        // Reuse the same landscape paths as a mirrored, vertically compressed reflection.
        // Weak devices avoid the second geometry pass entirely.
        if(!weak&&!quality.reduced()){
            int reflection=canvas.save();
            canvas.clipRect(0,WaterAtmosphere.HORIZON,1,1);
            canvas.translate(0,WaterAtmosphere.HORIZON*(1+.58f));
            canvas.scale(1,-.58f);
            drawLandscape(canvas);
            canvas.restoreToCount(reflection);
        }
        atmosphere.waterSurface(canvas,landscapePhase,night,fog,cloud,wind,rain);
        drawLandscape(canvas);
        atmosphere.fog(canvas,fog,night,landscapePhase);
        drawPrecipitation(canvas,w/h);
        if(selectedScene==LiveSceneOptions.Scene.WINDOW&&indoor!=null)indoor.window(canvas,landscapePhase,rain,snow,night,w/h);
        }
        } // Fully opaque fade needs only the final black fill, not the underlying scene.
        if(shade>0){paint.setColor(shade<<24);canvas.drawRect(0,0,1,1,paint);}
        canvas.restoreToCount(saved);removeCallbacks(frame);
        if(measure||adaptive||sessionMeasure){
            long duration=System.nanoTime()-drawStart;
            if(measure){benchmark.record(drawStart,duration);benchmarkGpuUsed|=gpuUsed;benchmarkPhotoUsed|=photo;}
            if(sessionMeasure){
                diagnostics.frame(now,interval,duration,quality.tier(),
                    benchmarkScheduledPeriod>0?benchmarkScheduledPeriod:quality.periodMs(),selectedScene.id);
                benchmarkGpuUsed|=gpuUsed;benchmarkPhotoUsed|=photo;
            }
            if(adaptive)quality.record(now,duration,interval);
        }
        if(running()&&motionEnabled){
            int period=quality.periodMs();
            if(diagnostics!=null)benchmarkScheduledPeriod=period;
            postDelayed(frame,AmbientFrameStats.delay(period,SystemClock.uptimeMillis()-now));
        }
    }
}
