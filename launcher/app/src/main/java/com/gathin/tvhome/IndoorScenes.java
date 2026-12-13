package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Matrix;
import java.util.Random;

/** Original procedural domestic scenes; all coordinates normalized and paths reused. */
final class IndoorScenes {
    private static final double TAU=2*Math.PI;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path flame=new Path(),tail=new Path(),plant=new Path();
    private final Matrix transform=new Matrix();
    private final int flames,fish;
    private final boolean weak;
    private final float[] emberX,emberY,emberR;
    private final Path[] bark=new Path[4];
    private final float[] x,y,size;
    private final Shader firebox=new LinearGradient(0,0,0,1,0xff090708,0xff2b1510,Shader.TileMode.CLAMP);
    private final Shader water=new LinearGradient(0,0,0,1,0xff16485d,0xff031c29,Shader.TileMode.CLAMP);
    private final Shader fire=new LinearGradient(0,-1,0,0,
        new int[]{0x00ff3b0a,0xafff5516,0xffff9a25,0xffffcc66,0xffd85c1b},
        new float[]{0,.17f,.52f,.83f,1},Shader.TileMode.CLAMP);
    private final Shader core=new LinearGradient(0,-1,0,0,
        new int[]{0x00ffc65f,0xbaffd78b,0xfffff3bf,0xffff8c38},null,Shader.TileMode.CLAMP);
    private final Shader log=new LinearGradient(0,.84f,0,.95f,
        new int[]{0xffa85329,0xff3b1a10,0xff1a1010,0xff2e160f},null,Shader.TileMode.CLAMP);
    private final Shader glow=new RadialGradient(0,0,1,new int[]{0x80e77b33,0x00e77b33},null,Shader.TileMode.CLAMP);
    IndoorScenes(boolean weak){
        this.weak=weak;
        flames=IndoorScenePolicy.flames(weak);fish=IndoorScenePolicy.fish(weak);
        int n=IndoorScenePolicy.drops(weak);x=new float[n];y=new float[n];size=new float[n];
        Random rng=new Random(129);
        for(int i=0;i<n;i++){x[i]=rng.nextFloat();y[i]=rng.nextFloat();size[i]=.6f+rng.nextFloat();}
        int embers=weak?24:72;
        emberX=new float[embers];emberY=new float[embers];emberR=new float[embers];
        for(int i=0;i<embers;i++){
            emberX[i]=rng.nextFloat();emberY[i]=.93f+rng.nextFloat()*.07f;
            emberR[i]=.003f+rng.nextFloat()*.009f;
        }
        for(int i=0;i<bark.length;i++){
            bark[i]=new Path();
            for(int j=0;j<(weak?5:14);j++){
                float xx=.02f+rng.nextFloat()*.27f,yy=.855f+rng.nextFloat()*.08f;
                bark[i].moveTo(xx,yy);bark[i].lineTo(Math.min(.33f,xx+.02f+rng.nextFloat()*.06f),yy+.006f*(rng.nextFloat()-.5f));
            }
        }
        tail.moveTo(-.65f,0);tail.lineTo(-1.25f,-.55f);tail.lineTo(-1.25f,.55f);tail.close();
    }
    private static float wave(float phase,int cycles,float offset){
        return (float)Math.sin(TAU*phase*cycles/ArtisticScenePolicy.PERIOD+offset);
    }
    private void rect(Canvas c,int color,float l,float t,float r,float b){
        p.setColor(color);c.drawRect(l,t,r,b,p);
    }
    private void background(Canvas c,Shader shader){
        p.setShader(shader);p.setAlpha(255);c.drawRect(0,0,1,1,p);p.setShader(null);
    }
    void fireplace(Canvas c,float phase){
        // Entire frame is the interior of the firebox, not a room or a TV frame.
        background(c,firebox);
        for(int row=0;row<5;row++){
            float yy=.08f+row*.16f;
            rect(c,0xff160d0b,0,yy,1,yy+.003f);
            for(int col=0;col<6;col++){
                float xx=(col+(row%2)*.5f)/6f;
                rect(c,0xff160d0b,xx,yy,xx+.002f,yy+.16f);
            }
        }
        transform.reset();transform.setScale(.70f,.83f);transform.postTranslate(.5f,.82f);
        glow.setLocalMatrix(transform);p.setShader(glow);p.setAlpha(215);
        c.drawRect(0,0,1,1,p);p.setShader(null);
        for(int i=0;i<flames;i++){
            float center=.12f+i*.76f/Math.max(1,flames-1);
            float h=FireGlassMotion.flameHeight(phase,i,size[i],x[i]*6);
            float bend=FireGlassMotion.flameBend(phase,i,y[i]*6);
            int saved=c.save();c.translate(center,.88f);c.scale(.11f,h);
            flame.rewind();flame.moveTo(-.85f,0);
            flame.cubicTo(-1.1f,-.35f,bend-.65f,-.5f,bend-.23f,-.71f);
            flame.cubicTo(bend+.12f,-.8f,bend-.09f,-.93f,bend,-1);
            flame.cubicTo(bend+.42f,-.68f,.65f,-.52f,.82f,-.28f);
            flame.cubicTo(1,-.12f,.85f,-.04f,.78f,0);flame.close();
            p.setShader(fire);p.setAlpha(215);c.drawPath(flame,p);p.setShader(null);
            if(!weak||i%2==0){
                c.scale(.55f,.71f);
                p.setShader(core);p.setAlpha(195);c.drawPath(flame,p);p.setShader(null);
            }
            c.restoreToCount(saved);
        }
        for(int i=0;i<flames*2;i++){
            float t=IndoorScenePolicy.progress(phase,67+i%5,y[i]);
            float xx=.12f+x[i]*.76f+.025f*wave(phase,29,x[i]*6);
            p.setColor(0xffffb756);p.setAlpha(Math.round(180*(1-t)));
            c.drawOval(xx,.88f-t*.65f,xx+.004f,.888f-t*.65f,p);
        }
        // Overlapping charred logs and glowing ember bed within the firebox only.
        rect(c,0xff30120b,0,.94f,1,1);
        for(int i=0;i<emberX.length;i++){
            float r=emberR[i];
            p.setColor(0xffe96928);p.setAlpha(100+Math.round(65*wave(phase,29+i%7,emberX[i]*9)));
            c.drawOval(emberX[i]-r,emberY[i]-r*.7f,emberX[i]+r,emberY[i]+r*.7f,p);
        }
        for(int i=0;i<4;i++){
            int saved=c.save();float xx=.10f+i*.21f;
            c.rotate(i%2==0?7f:-8f,xx+.14f,.88f);
            p.setShader(log);p.setAlpha(255);c.drawRoundRect(xx,.84f,xx+.34f,.95f,.025f,.03f,p);p.setShader(null);
            int barkSave=c.save();c.translate(xx,0);p.setColor(0xff170e0c);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.003f);c.drawPath(bark[i],p);
            p.setStyle(Paint.Style.FILL);c.restoreToCount(barkSave);
            p.setColor(0xffb36e3b);c.drawOval(xx+.30f,.853f,xx+.34f,.938f,p);
            p.setColor(0xff4b2818);c.drawOval(xx+.309f,.867f,xx+.332f,.923f,p);
            c.restoreToCount(saved);
        }
    }
    void aquarium(Canvas c,float phase,float aspect){
        background(c,water);
        for(int i=0;i<fish;i++){
            float travel=IndoorScenePolicy.progress(phase,3+i%3,x[i]);
            boolean right=i%2==0;
            float xx=right?travel*1.35f-.175f:1.175f-travel*1.35f;
            float yy=.12f+y[i]*.56f+.025f*wave(phase,11,y[i]*6);
            float r=.031f*size[i];
            int saved=c.save();c.translate(xx,yy);c.scale(right?r:-r,r*aspect);
            p.setColor(i%3==0?0xffdda763:i%3==1?0xff69b8cb:0xffa9cdb5);
            c.drawPath(tail,p);c.drawOval(-.8f,-.42f,1,.42f,p);
            p.setColor(0xff183646);c.drawCircle(.65f,-.08f,.085f,p);c.restoreToCount(saved);
        }
        rect(c,0xff152b2d,0,.87f,1,1);
        for(int i=0;i<fish;i++){
            float xx=x[i],h=.08f+size[i]*.12f;
            float sway=.045f*wave(phase,13,x[i]*6);
            plant.rewind();plant.moveTo(xx,.9f);
            plant.quadTo(xx+sway,.9f-h*.55f,xx+sway*.5f,.9f-h);
            p.setColor(i%2==0?0xff427f72:0xff356d63);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.008f);
            c.drawPath(plant,p);p.setStyle(Paint.Style.FILL);
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.0015f);
        for(int i=0;i<x.length;i++){
            float t=IndoorScenePolicy.progress(phase,9+i%5,y[i]);
            float yy=1-t,xx=x[i]+.012f*wave(phase,17,x[i]*6);
            p.setColor(0xffc7edf0);p.setAlpha(Math.round(85*Math.min(1,t*8)));
            float r=.0025f*size[i];c.drawOval(xx-r,yy-r*aspect,xx+r,yy+r*aspect,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    void window(Canvas c,float phase,float rain,float night,float aspect){
        // Fixed drop slots fade individually with rain intensity; no abrupt count changes.
        for(int i=0;i<x.length;i++){
            float t=IndoorScenePolicy.progress(phase,23+i%9,y[i]);
            float opacity=FireGlassMotion.dropAlpha(rain,t,i/(float)x.length);
            if(opacity<=0)continue;
            float xx=.035f+x[i]*.93f+.002f*wave(phase,13,x[i]*6),yy=.03f+t*.94f;
            float r=.002f*size[i],ry=r*aspect*(1.15f+t*.65f);
            // Dark rim, transparent-looking body and narrow highlight approximate wet glass.
            p.setColor(0xff253b49);p.setAlpha(Math.round(100*opacity));
            c.drawOval(xx-r,yy-ry,xx+r,yy+ry,p);
            p.setColor(0xffc7e2eb);p.setAlpha(Math.round(95*opacity*(1-night*.3f)));
            c.drawOval(xx-r*.65f,yy-ry*.68f,xx+r*.65f,yy+ry*.75f,p);
            p.setColor(0xfff0f8ff);p.setAlpha(Math.round(165*opacity));
            c.drawOval(xx-r*.55f,yy-ry*.65f,xx-r*.08f,yy-ry*.12f,p);
            if(!weak||i%2==0){
                p.setColor(0xffbcd5df);p.setAlpha(Math.round(45*opacity));
                p.setStrokeWidth(.0008f);c.drawLine(xx,yy-ry,xx,yy-ry-.025f*size[i]*t,p);
            }
        }
        int frame=LandscapeLayers.mix(0xff504a43,0xff181e27,night);
        // Edge-to-edge window: only frame, panes, outdoor view and glass drops.
        rect(c,frame,0,0,1,.025f);rect(c,frame,0,.975f,1,1);
        rect(c,frame,0,0,.015f,1);rect(c,frame,.985f,0,1,1);
        rect(c,frame,.494f,.025f,.506f,.975f);
    }
}
