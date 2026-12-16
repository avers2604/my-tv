package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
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
    private final Path flame=new Path(),frostBranch=new Path(),dropLens=new Path(),runoffTrail=new Path();
    private final Rect lensSource=new Rect();
    private final int[] lensPixels=new int[4];
    private final boolean[] claimedBeads;
    private final Path runoffTip=new Path();
    private final Path glassPanes=new Path();
    private final RectF lensTarget=new RectF();
    private final Paint texturePaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float[] heatVertices=new float[17*11*2];
    private Bitmap fireboxTexture;
    private boolean textureAttempted;
    private final Matrix transform=new Matrix();
    private final int flames;
    private final boolean weak;
    private final FlameNoise flameNoise;
    private final float[] emberX,emberY,emberR;
    private final float[] sparkFrame,glassFrame;
    private final Path[] bark=new Path[4];
    private final float[] x,y,size;
    private final Shader firebox=new LinearGradient(0,0,0,1,0xff090708,0xff2b1510,Shader.TileMode.CLAMP);
    private final Shader fire=new LinearGradient(0,-1,0,0,
        new int[]{0x00ff3b0a,0xafff5516,0xffff9a25,0xffffcc66,0xffd85c1b},
        new float[]{0,.17f,.52f,.83f,1},Shader.TileMode.CLAMP);
    private final Shader core=new LinearGradient(0,-1,0,0,
        new int[]{0x00ffc65f,0xbaffd78b,0xfffff3bf,0xffff8c38},null,Shader.TileMode.CLAMP);
    private final Shader log=new LinearGradient(0,.84f,0,.95f,
        new int[]{0xffa85329,0xff3b1a10,0xff1a1010,0xff2e160f},null,Shader.TileMode.CLAMP);
    private final Shader glow=new RadialGradient(0,0,1,new int[]{0x80e77b33,0x00e77b33},null,Shader.TileMode.CLAMP);
    private final Shader localGlow=new RadialGradient(0,0,1,
        new int[]{0x65ff9a42,0x25e26c20,0x00e26c20},new float[]{0,.48f,1},Shader.TileMode.CLAMP);
    IndoorScenes(boolean weak){
        this.weak=weak;
        glassPanes.addRect(GlassPaneOptics.LEFT,GlassPaneOptics.TOP,GlassPaneOptics.MULLION_LEFT,GlassPaneOptics.BOTTOM,Path.Direction.CW);
        glassPanes.addRect(GlassPaneOptics.MULLION_RIGHT,GlassPaneOptics.TOP,GlassPaneOptics.RIGHT,GlassPaneOptics.BOTTOM,Path.Direction.CW);
        flameNoise=weak?null:new FlameNoise(129);
        flames=IndoorScenePolicy.flames(weak);
        sparkFrame=new float[flames*2*4];
        int n=IndoorScenePolicy.drops(weak);x=new float[n];y=new float[n];size=new float[n];glassFrame=new float[8*n];claimedBeads=new boolean[n];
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
    private void fireboxWall(Canvas c){
        background(c,firebox);
        for(int row=0;row<5;row++){
            float yy=.08f+row*.16f;
            rect(c,0xff160d0b,0,yy,1,yy+.003f);
            for(int col=0;col<6;col++){
                float xx=(col+(row%2)*.5f)/6f;
                rect(c,0xff160d0b,xx,yy,xx+.002f,yy+.16f);
            }
        }
    }
    void fireplace(Canvas c,float phase){fireplace(c,phase,true);}
    void fireplace(Canvas c,float phase,boolean motion){
        // Entire frame is the firebox. Warp only the wall behind the flame, never logs or frame.
        if(!weak&&motion&&!textureAttempted){
            textureAttempted=true;
            Bitmap candidate=null;
            try{
                candidate=Bitmap.createBitmap(480,270,Bitmap.Config.ARGB_8888);
                Canvas wall=new Canvas(candidate);
                wall.scale(480,270);fireboxWall(wall);
                fireboxTexture=candidate;candidate=null;
            }catch(RuntimeException|OutOfMemoryError unavailable){fireboxTexture=null;}
            finally{if(candidate!=null)candidate.recycle();}
        }
        if(fireboxTexture!=null&&motion){
            DomesticMotion.heatMesh(heatVertices,16,10,phase,1);
            c.drawBitmapMesh(fireboxTexture,16,10,heatVertices,0,null,0,texturePaint);
        }else fireboxWall(c);
        fireOverlay(c,phase,false);
    }
    void fireOverlay(Canvas c,float phase,boolean photographic){fireOverlay(c,phase,photographic,false);}
    void fireOverlay(Canvas c,float phase,boolean photographic,boolean registeredFire){
        transform.reset();transform.setScale(.70f,.83f);transform.postTranslate(.5f,.82f);
        glow.setLocalMatrix(transform);p.setShader(glow);
        p.setAlpha(Math.round(130+100*AmbientLightMotion.fire(phase,0)));
        c.drawRect(0,0,1,1,p);p.setShader(null);
        // Independent, overlapping warm light sources close to the fixed log bed.
        for(int i=0;i<(weak?2:4);i++){
            float power=AmbientLightMotion.fire(phase,i+1);
            float cx=.18f+i*.64f/(weak?1:3),rx=.20f+.055f*power,ry=.33f+.08f*power;
            transform.reset();transform.setScale(rx,ry);transform.postTranslate(cx,.86f);
            localGlow.setLocalMatrix(transform);p.setShader(localGlow);
            p.setAlpha(Math.round(75+135*power));
            c.drawRect(cx-rx,.86f-ry,cx+rx,Math.min(1,.86f+ry),p);p.setShader(null);
        }
        // The registered photo already contains flame shapes; avoid a second opaque cartoon flame.
        if(!registeredFire)for(int i=0;i<flames;i++){
            float center=.12f+i*.76f/Math.max(1,flames-1);
            float h=FireGlassMotion.flameHeight(phase,i,size[i],x[i]*6);
            float bend=FireGlassMotion.flameBend(phase,i,y[i]*6);
            if(flameNoise!=null){
                float turbulence=flameNoise.sample(phase,i);
                h=Math.max(.2f,Math.min(.8f,h+.035f*turbulence));
                bend+=.12f*turbulence;
            }
            float width=NaturalMotion.flameWidth(phase,i,x[i]);
            int opacity=NaturalMotion.flameOpacity(phase,i,y[i]);
            int saved=c.save();c.translate(center,.88f);c.scale(.11f*width,h);
            flame.rewind();flame.moveTo(-.85f,0);
            flame.cubicTo(-1.1f,-.35f,bend-.65f,-.5f,bend-.23f,-.71f);
            flame.cubicTo(bend+.12f,-.8f,bend-.09f,-.93f,bend,-1);
            flame.cubicTo(bend+.42f,-.68f,.65f,-.52f,.82f,-.28f);
            flame.cubicTo(1,-.12f,.85f,-.04f,.78f,0);flame.close();
            p.setShader(fire);p.setAlpha(opacity);c.drawPath(flame,p);p.setShader(null);
            if(!weak||i%2==0){
                c.scale(.55f,.71f);
                p.setShader(core);p.setAlpha(Math.min(225,opacity+15));c.drawPath(flame,p);p.setShader(null);
            }
            c.restoreToCount(saved);
        }
        FireParticleMotion.sparks(x,y,size,flames*2,phase,sparkFrame);
        for(int i=0;i<flames*2;i++){
            int k=4*i;float xx=sparkFrame[k],yy=sparkFrame[k+1],alpha=sparkFrame[k+2],radius=sparkFrame[k+3];
            if(alpha<=0)continue;
            p.setColor(0xffff7830);p.setAlpha(Math.round(75*alpha));
            c.drawOval(xx-radius*1.6f,yy-radius*1.8f,xx+radius*1.6f,yy+radius*2.7f,p);
            p.setColor(0xffffd78d);p.setAlpha(Math.round(240*alpha));
            c.drawOval(xx-radius*.45f,yy-radius*.75f,xx+radius*.45f,yy+radius*.75f,p);
        }
        // Overlapping charred logs and glowing ember bed within the firebox only.
        if(!photographic)rect(c,0xff30120b,0,.94f,1,1);
        for(int i=0;i<emberX.length;i++){
            float r=emberR[i];
            float pulse=FireParticleMotion.ember(phase,i,emberX[i]);
            p.setColor(0xffd34d16);p.setAlpha(Math.round(45+100*pulse));
            c.drawOval(emberX[i]-r,emberY[i]-r*.7f,emberX[i]+r,emberY[i]+r*.7f,p);
            p.setColor(0xffffc15a);p.setAlpha(Math.round(40+165*pulse*pulse));
            c.drawOval(emberX[i]-r*.45f,emberY[i]-r*.30f,emberX[i]+r*.45f,emberY[i]+r*.30f,p);
        }
        if(!photographic)for(int i=0;i<4;i++){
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
    void window(Canvas c,float phase,float rain,float night,float aspect){
        window(c,phase,rain,0,night,aspect);
    }
    void window(Canvas c,float phase,float rain,float snow,float night,float aspect){
        window(c,phase,rain,snow,night,aspect,null);
    }
    void window(Canvas c,float phase,float rain,float snow,float night,float aspect,Bitmap view){
        int glassSave=c.save();
        try{
        c.clipPath(glassPanes);
        // Fixed drop slots fade individually with rain intensity; no abrupt count changes.
        // Snow is an artistic frost cue, not measured glass temperature.
        float frost=DomesticMotion.frost(snow);
        if(frost>0){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.0008f);
            p.setColor(0xffe3f5ff);p.setAlpha(Math.round(125*frost));
            for(int i=0;i<(weak?12:32);i++){
                float xx=.024f+x[i]*.075f,yy=.035f+y[i]*.93f;
                boolean right=i%2==0;
                if(right)xx=1-xx;
                float sign=right?-1:1,len=.018f+.032f*x[i];
                float reach=.4f+.6f*frost;len*=reach;
                frostBranch.rewind();frostBranch.moveTo(xx,yy);
                frostBranch.lineTo(xx+sign*len,yy-.016f);
                for(int j=1;j<=3;j++){
                    float a=j/4f,bx=xx+sign*len*a,by=yy-.016f*a;
                    float twig=.012f*reach*(1-.18f*j);
                    frostBranch.moveTo(bx,by);frostBranch.lineTo(bx+sign*twig,by-twig);
                    frostBranch.moveTo(bx,by);frostBranch.lineTo(bx+sign*twig,by+twig);
                    if(!weak){
                        p.setAlpha(Math.round(125*frost));
                        for(int side=-1;side<=1;side+=2){
                            float tx=bx+sign*twig*.55f,ty=by+side*twig*.55f;
                            float fine=twig*DomesticMotion.frost((frost-.25f)/.75f);
                            frostBranch.moveTo(tx,ty);
                            frostBranch.lineTo(tx+sign*fine*.37f,ty+side*fine*.45f);
                        }
                    }
                }
                c.drawPath(frostBranch,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        GlassDropBatch.fill(x,y,size,x.length,phase,rain,aspect,glassFrame);
        GlassRunoff.prepare(glassFrame,x,!weak,claimedBeads);
        for(int i=0;i<x.length;i++){
            int k=i*8;
            float opacity=glassFrame[k+4];
            if(opacity<=0)continue;
            boolean bead=i%3==0;
            float yy=glassFrame[k+1],r=glassFrame[k+2],ry=glassFrame[k+3];
            float xx=glassFrame[k];
            boolean refracted=false;
            // Local optical approximation: sample the photographic outdoor view under a curved drop.
            // Full profile only, at most fourteen small lenses. No intermediate bitmap or readback.
            if(view!=null&&!weak&&i<14&&opacity>.15f){
                if(GlassPaneOptics.source(view.getWidth(),view.getHeight(),xx,yy,r,ry,glassFrame[k+7],bead,lensPixels)){
                    lensSource.set(lensPixels[0],lensPixels[1],lensPixels[2],lensPixels[3]);
                    lensTarget.set(xx-r,yy-ry,xx+r,yy+ry);
                    dropLens.rewind();dropLens.addOval(lensTarget,Path.Direction.CW);
                    int lens=c.save();
                    try{
                        c.clipPath(dropLens);
                        texturePaint.setAlpha(Math.round(220*opacity));
                        c.drawBitmap(view,lensSource,lensTarget,texturePaint);
                        refracted=true;
                    }finally{texturePaint.setAlpha(255);c.restoreToCount(lens);}
                }
            }
            // Dark rim, transparent-looking body and narrow highlight approximate wet glass.
            p.setColor(0xff253b49);p.setAlpha(Math.round(100*opacity));
            if(refracted){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.00065f);}
            c.drawOval(xx-r,yy-ry,xx+r,yy+ry,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xffc7e2eb);p.setAlpha(Math.round((refracted?26:95)*opacity*(1-night*.3f)));
            c.drawOval(xx-r*.65f,yy-ry*.68f,xx+r*.65f,yy+ry*.75f,p);
            p.setColor(0xfff0f8ff);p.setAlpha(Math.round(165*opacity));
            c.drawOval(xx-r*.55f,yy-ry*.65f,xx-r*.08f,yy-ry*.12f,p);
            if(!weak){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.0005f);
                p.setColor(0xffe6f5fb);p.setAlpha(Math.round(92*opacity));
                c.drawArc(xx-r*.79f,yy-ry*.82f,xx+r*.79f,yy+ry*.82f,25,78,false,p);
                p.setStyle(Paint.Style.FILL);
            }
            if(!bead&&(!weak||i%2==0)){
                float head=yy-ry,top=Math.min(head,glassFrame[k+5]),curve=glassFrame[k+6];
                if(head-top>.001f){
                    runoffTrail.rewind();runoffTrail.moveTo(xx,head);
                    float midX=xx+curve*.6f,midY=(head+top)*.5f;
                    if(weak)runoffTrail.quadTo(xx+curve,midY,xx+curve*.4f,top);
                    else{
                        // Split one quadratic at t=.5, taper toward the older wet trace.
                        runoffTrail.quadTo(xx+curve*.5f,(head+midY)*.5f,midX,midY);
                        runoffTip.rewind();runoffTip.moveTo(midX,midY);
                        runoffTip.quadTo(xx+curve*.7f,(midY+top)*.5f,xx+curve*.4f,top);
                    }
                    p.setStyle(Paint.Style.STROKE);
                    float width=weak?.0015f:Math.max(.0008f,Math.min(.0022f,r*.65f));
                    p.setColor(0xff263c49);p.setAlpha(Math.round(70*opacity));
                    p.setStrokeWidth(width);c.drawPath(runoffTrail,p);
                    p.setColor(0xffc7e2eb);p.setAlpha(Math.round(85*opacity));
                    p.setStrokeWidth(width*.47f);c.drawPath(runoffTrail,p);
                    if(!weak){
                        p.setColor(0xffc7e2eb);p.setAlpha(Math.round(45*opacity));
                        p.setStrokeWidth(width*.26f);c.drawPath(runoffTip,p);
                    }
                    p.setStyle(Paint.Style.FILL);
                }
            }
        }
        }finally{p.setStyle(Paint.Style.FILL);c.restoreToCount(glassSave);}
        int frame=LandscapeLayers.mix(0xff504a43,0xff181e27,night);
        // Edge-to-edge window: only frame, panes, outdoor view and glass drops.
        rect(c,frame,0,0,1,GlassPaneOptics.TOP);rect(c,frame,0,GlassPaneOptics.BOTTOM,1,1);
        rect(c,frame,0,0,GlassPaneOptics.LEFT,1);rect(c,frame,GlassPaneOptics.RIGHT,0,1,1);
        rect(c,frame,GlassPaneOptics.MULLION_LEFT,GlassPaneOptics.TOP,GlassPaneOptics.MULLION_RIGHT,GlassPaneOptics.BOTTOM);
    }
}
