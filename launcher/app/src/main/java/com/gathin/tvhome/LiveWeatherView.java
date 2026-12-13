package com.gathin.tvhome;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import java.time.LocalTime;
import java.util.Random;

/** Self-contained procedural weather scene. No bitmap, media, or network activity in draw. */
final class LiveWeatherView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean weak;
    private final float[] px,py,speed;
    private final long epoch=SystemClock.uptimeMillis();
    private boolean active,night;
    private LiveWeatherPolicy.Kind kind=LiveWeatherPolicy.Kind.NEUTRAL;
    private Shader sky;
    private final Runnable frame=this::invalidate;
    private final Runnable weatherTick=new Runnable(){
        @Override public void run(){
            if(!running())return;
            readWeather();
            invalidate();
            postDelayed(this,60_000L);
        }
    };
    LiveWeatherView(Context context){
        super(context);
        ActivityManager manager=context.getSystemService(ActivityManager.class);
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        if(manager!=null)manager.getMemoryInfo(info);
        weak=manager!=null&&PerformancePolicy.lite(PerformancePolicy.AUTO,manager.isLowRamDevice(),info.totalMem);
        int n=LiveWeatherPolicy.particles(weak);
        px=new float[n];py=new float[n];speed=new float[n];
        Random rng=new Random(731);
        for(int i=0;i<n;i++){px[i]=rng.nextFloat();py[i]=rng.nextFloat();speed[i]=0.5f+rng.nextFloat();}
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
        sky=gradient();
    }
    void setActive(boolean value){
        active=value;sync();
    }
    private boolean running(){
        return active&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&hasWindowFocus()&&isShown();
    }
    private void sync(){
        removeCallbacks(frame);removeCallbacks(weatherTick);
        if(running()){
            readWeather();invalidate();postDelayed(weatherTick,60_000L);
        }
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();sync();}
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(frame);removeCallbacks(weatherTick);super.onDetachedFromWindow();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);sync();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);sync();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);sync();}
    private void readWeather(){
        String city=HomeWeather.city(getContext());
        HomeWeather.Reading r=city.isEmpty()?null:HomeWeather.cached(getContext(),city);
        boolean fresh=r!=null&&city.equals(r.city)&&LiveWeatherPolicy.fresh(r.timestamp,System.currentTimeMillis());
        int hour=LocalTime.now().getHour();
        boolean nextNight=LiveWeatherPolicy.night(fresh?r.isDay:-1,hour<7||hour>=19);
        LiveWeatherPolicy.Kind next=fresh?LiveWeatherPolicy.kind(r.weatherCode):LiveWeatherPolicy.Kind.NEUTRAL;
        if(nextNight!=night||next!=kind){night=nextNight;kind=next;sky=gradient();}
    }
    private Shader gradient(){
        boolean overcast=kind==LiveWeatherPolicy.Kind.RAIN||kind==LiveWeatherPolicy.Kind.FOG
            ||kind==LiveWeatherPolicy.Kind.STORM||kind==LiveWeatherPolicy.Kind.SNOW;
        int top=night?0xff06101f:overcast?0xff45566a:0xff185b94;
        int bottom=night?0xff233547:overcast?0xff98a8b4:0xff9ec8da;
        return new LinearGradient(0,0,0,1,top,bottom,Shader.TileMode.CLAMP);
    }
    private static float wrap(float value){return value-(float)Math.floor(value);}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float w=getWidth(),h=getHeight();
        if(w<=0||h<=0)return;
        float t=(SystemClock.uptimeMillis()-epoch)%3_600_000L/1000f;
        int saved=canvas.save();
        canvas.scale(w,h);
        paint.setShader(sky);paint.setAlpha(255);canvas.drawRect(0,0,1,1,paint);paint.setShader(null);
        if(night&&(kind==LiveWeatherPolicy.Kind.CLEAR||kind==LiveWeatherPolicy.Kind.NEUTRAL)){
            paint.setColor(0x99ffffff);
            for(int i=0;i<px.length/2;i++)canvas.drawOval(px[i],py[i]*0.64f,px[i]+0.0015f,py[i]*0.64f+0.0027f,paint);
        }
        if(kind!=LiveWeatherPolicy.Kind.CLEAR){
            paint.setColor(night?0x223c5169:0x35ffffff);
            int clouds=weak?3:7;
            for(int i=0;i<clouds;i++){
                float x=wrap(px[i]+t*0.003f*speed[i])*1.5f-0.25f,y=0.1f+py[i]*0.38f;
                canvas.drawOval(x-0.18f,y-0.035f,x+0.18f,y+0.065f,paint);
                canvas.drawOval(x-0.07f,y-0.065f,x+0.12f,y+0.04f,paint);
            }
        }
        // Low-poly horizon: artwork generated locally, not a photograph or video.
        paint.setColor(night?0xff132839:0xff42667a);
        canvas.drawRect(0,0.70f,1,1,paint);
        paint.setColor(night?0xff192f3d:0xff638e9c);
        for(int i=0;i<(weak?4:9);i++){
            float y=0.74f+i*0.025f,x=wrap(px[i]+t*0.012f*speed[i]);
            canvas.drawRect(x*0.8f,y,x*0.8f+0.18f,y+0.002f,paint);
        }
        if(kind==LiveWeatherPolicy.Kind.FOG){
            paint.setColor(0x339aafbb);
            for(int i=0;i<(weak?3:6);i++){
                float x=wrap(px[i]+t*0.004f)*1.6f-0.3f,y=0.33f+i*0.10f;
                canvas.drawOval(x-0.52f,y,x+0.52f,y+0.17f,paint);
            }
        }
        if(kind==LiveWeatherPolicy.Kind.SNOW||kind==LiveWeatherPolicy.Kind.RAIN||kind==LiveWeatherPolicy.Kind.STORM){
            boolean snow=kind==LiveWeatherPolicy.Kind.SNOW;
            paint.setColor(snow?0xbbffffff:0x99c3dcec);
            paint.setStrokeWidth(0.001f);
            for(int i=0;i<px.length;i++){
                float x=wrap(px[i]+t*(snow?0.008f:0.03f)*speed[i]);
                float y=wrap(py[i]+t*(snow?0.045f:0.55f)*speed[i]);
                if(snow)canvas.drawOval(x,y,x+0.003f*speed[i],y+0.005f*speed[i],paint);
                else canvas.drawLine(x,y,x-0.008f,y-0.035f,paint);
            }
        }
        canvas.restoreToCount(saved);
        removeCallbacks(frame);
        if(running())postDelayed(frame,LiveWeatherPolicy.frameMs(weak));
    }
}
