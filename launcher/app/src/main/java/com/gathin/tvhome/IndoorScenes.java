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
    private final float[] x,y,size;
    private final Shader firebox=new LinearGradient(0,0,0,1,0xff090708,0xff2b1510,Shader.TileMode.CLAMP);
    private final Shader water=new LinearGradient(0,0,0,1,0xff16485d,0xff031c29,Shader.TileMode.CLAMP);
    private final Shader fire=new LinearGradient(0,-1,0,0,new int[]{0xffff723b,0xffffbd55,0xffffe0a1},null,Shader.TileMode.CLAMP);
    private final Shader glow=new RadialGradient(0,0,1,new int[]{0x80e77b33,0x00e77b33},null,Shader.TileMode.CLAMP);
    IndoorScenes(boolean weak){
        flames=IndoorScenePolicy.flames(weak);fish=IndoorScenePolicy.fish(weak);
        int n=IndoorScenePolicy.drops(weak);x=new float[n];y=new float[n];size=new float[n];
        Random rng=new Random(129);
        for(int i=0;i<n;i++){x[i]=rng.nextFloat();y[i]=rng.nextFloat();size[i]=.6f+rng.nextFloat();}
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
            float h=.35f+size[i]*.19f+.065f*wave(phase,73+i*3,x[i]*6);
            int saved=c.save();c.translate(center,.88f);c.scale(.11f,h);
            float bend=.35f*wave(phase,61+i*2,y[i]*6);
            flame.rewind();flame.moveTo(-.85f,0);
            flame.cubicTo(-1.1f,-.4f,bend-.4f,-.7f,bend,-1);
            flame.cubicTo(bend+.12f,-.59f,1.1f,-.35f,.85f,0);flame.close();
            p.setShader(fire);p.setAlpha(185);c.drawPath(flame,p);p.setShader(null);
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
        for(int i=0;i<4;i++){
            int saved=c.save();float xx=.10f+i*.21f;
            c.rotate(i%2==0?7f:-8f,xx+.14f,.88f);
            p.setColor(0xff402015);c.drawRoundRect(xx,.84f,xx+.34f,.95f,.025f,.03f,p);
            p.setColor(0xffa74420);c.drawRoundRect(xx+.02f,.849f,xx+.31f,.865f,.01f,.009f,p);
            p.setColor(0xff21120e);c.drawRoundRect(xx+.05f,.90f,xx+.30f,.93f,.008f,.009f,p);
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
    void window(Canvas c,float phase,float rain,float night){
        int count=IndoorScenePolicy.visibleDrops(x.length,rain);
        for(int i=0;i<count;i++){
            float t=IndoorScenePolicy.progress(phase,23+i%9,y[i]);
            float xx=.035f+x[i]*.93f,yy=.03f+t*.94f;
            p.setColor(0xffd5ecf2);p.setAlpha(Math.round(95*rain));
            c.drawOval(xx,yy,xx+.004f*size[i],yy+.014f*size[i],p);
            p.setStrokeWidth(.0015f);c.drawLine(xx+.002f,yy,xx+.002f,yy-.026f*size[i],p);
        }
        int frame=LandscapeLayers.mix(0xff504a43,0xff181e27,night);
        // Edge-to-edge window: only frame, panes, outdoor view and glass drops.
        rect(c,frame,0,0,1,.025f);rect(c,frame,0,.975f,1,1);
        rect(c,frame,0,0,.015f,1);rect(c,frame,.985f,0,1,1);
        rect(c,frame,.494f,.025f,.506f,.975f);
    }
}
