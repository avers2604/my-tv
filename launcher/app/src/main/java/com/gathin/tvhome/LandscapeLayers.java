package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Random;

/** Original procedural landscape geometry. Paths are constructed once, in normalized coordinates. */
final class LandscapeLayers {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path far=new Path(),near=new Path(),shore=new Path(),snowLine=new Path(),pine=new Path();
    private final float[] trees,heights,phases;
    LandscapeLayers(boolean weak){
        ridge(far,0.54f,0.20f,weak?12:26,11);
        ridge(near,0.66f,0.15f,weak?10:21,17);
        ridge(shore,0.73f,0.045f,weak?8:17,42);
        ridge(snowLine,0.64f,0.09f,weak?10:21,17);
        pine.moveTo(0,-1);pine.lineTo(-0.15f,-0.65f);pine.lineTo(-0.07f,-0.65f);
        pine.lineTo(-0.24f,-0.34f);pine.lineTo(-0.12f,-0.34f);pine.lineTo(-0.31f,-0.05f);
        pine.lineTo(0.31f,-0.05f);pine.lineTo(0.12f,-0.34f);pine.lineTo(0.24f,-0.34f);
        pine.lineTo(0.07f,-0.65f);pine.lineTo(0.15f,-0.65f);pine.close();
        int n=LandscapeSeason.treeCount(weak);trees=new float[n];heights=new float[n];phases=new float[n];
        Random rng=new Random(87);
        for(int i=0;i<n;i++){
            // Keep the center open for the clock and lake view.
            trees[i]=i%2==0?0.02f+rng.nextFloat()*0.32f:0.66f+rng.nextFloat()*0.32f;
            heights[i]=0.055f+rng.nextFloat()*0.10f;phases[i]=rng.nextFloat()*6.28f;
        }
    }
    private static void ridge(Path path,float y,float amplitude,int segments,long seed){
        Random rng=new Random(seed);
        path.moveTo(0,0.73f);
        for(int i=0;i<=segments;i++){
            float x=(float)i/segments;
            float wave=(float)(0.5+0.5*Math.sin(x*13+seed));
            path.lineTo(x,y-amplitude*(0.25f+0.75f*wave)*(.55f+.45f*rng.nextFloat()));
        }
        path.lineTo(1,0.73f);path.close();
    }
    static int mix(int a,int b,float f){
        int r=Math.round(((a>>16)&255)*(1-f)+((b>>16)&255)*f);
        int g=Math.round(((a>>8)&255)*(1-f)+((b>>8)&255)*f);
        int bl=Math.round((a&255)*(1-f)+(b&255)*f);
        return 0xff000000|(r<<16)|(g<<8)|bl;
    }
    private void fill(Canvas c,Path path,int color){p.setColor(color);c.drawPath(path,p);}
    void draw(Canvas c,LandscapeSeason season,float night,float fog,float wind,float phase){
        int distant=mix(mix(season.distant,0xff263c50,night),0xff8b9eaa,fog*.45f);
        int middle=mix(mix(season.shore,0xff1a303c,night),0xff778b94,fog*.35f);
        fill(c,far,distant);fill(c,near,middle);
        if(season.snow>0){
            p.setColor(mix(0xffd5e0e5,0xff5b7182,night));p.setAlpha(Math.round(100*season.snow));
            c.drawPath(snowLine,p);
        }
        fill(c,shore,mix(season.shore,0xff142830,night));
        for(int i=0;i<trees.length;i++){
            float height=heights[i];
            int saved=c.save();
            c.translate(trees[i],0.727f);
            c.scale(height*.65f,height);
            float sway=AtmospherePolicy.wave(phase,124,phases[i])*(0.5f+Math.abs(wind)*2f)+wind*2f;
            c.rotate(sway,0,0);
            p.setColor(mix(0xff574638,0xff172229,night));
            c.drawRect(-0.045f,-0.42f,0.045f,0,p);
            fill(c,pine,mix(season.tree,0xff0f252b,night));
            if(season.snow>0){
                p.setColor(mix(0xffcbd9df,0xff647c8a,night));p.setAlpha(Math.round(170*season.snow));
                c.drawRect(-0.12f,-0.35f,0.12f,-0.31f,p);
                c.drawRect(-0.19f,-0.12f,0.19f,-0.08f,p);
            }
            c.restoreToCount(saved);
        }
    }
}
