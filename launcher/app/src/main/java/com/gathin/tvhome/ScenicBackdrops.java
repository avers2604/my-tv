package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Random;

/** Original stylized silhouettes, not photo assets or exact geographic models. */
final class ScenicBackdrops {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path city=new Path(),tower=new Path(),island=new Path(),roof=new Path();
    private final float[] windowsX,windowsY;
    ScenicBackdrops(boolean weak){
        Random rng=new Random(781);
        city.moveTo(0,.73f);
        int blocks=weak?12:24;
        for(int i=0;i<blocks;i++){
            float x=(float)i/blocks,w=1f/blocks,h=.035f+rng.nextFloat()*.09f;
            city.lineTo(x,.69f);city.lineTo(x,.69f-h);
            city.lineTo(x+w*.82f,.69f-h);city.lineTo(x+w*.82f,.69f);
        }
        city.lineTo(1,.73f);city.close();
        // Architectural reference to Lakhta Center, intentionally stylized.
        tower.moveTo(.68f,.70f);tower.lineTo(.675f,.39f);tower.lineTo(.704f,.20f);
        tower.lineTo(.72f,.42f);tower.lineTo(.737f,.70f);tower.close();
        island.moveTo(0,.75f);island.lineTo(0,.62f);island.cubicTo(.12f,.58f,.24f,.65f,.35f,.69f);
        island.lineTo(.47f,.75f);island.close();
        roof.moveTo(.142f,.51f);roof.lineTo(.17f,.48f);roof.lineTo(.198f,.51f);roof.close();
        int n=weak?12:32;windowsX=new float[n];windowsY=new float[n];
        for(int i=0;i<n;i++){
            windowsX[i]=.015f+rng.nextFloat()*.96f;windowsY[i]=.66f+rng.nextFloat()*.025f;
        }
    }
    private void fill(Canvas c,Path path,int color){p.setColor(color);c.drawPath(path,p);}
    void city(Canvas c,float night,float fog,LandscapeSeason season){
        int body=LandscapeLayers.mix(0xff6a7981,0xff142638,night);
        body=LandscapeLayers.mix(body,0xffa0aab0,fog*.25f);
        fill(c,city,body);fill(c,tower,LandscapeLayers.mix(0xff829ca9,0xff253b50,night));
        p.setColor(LandscapeLayers.mix(0xff667b84,0xff1a3148,night));
        c.drawRect(0,.695f,1,.73f,p);
        if(season==LandscapeSeason.WINTER){
            p.setColor(LandscapeLayers.mix(0xffd0dbe0,0xff62778a,night));
            c.drawRect(0,.695f,1,.699f,p);
        }
        if(night>0){
            p.setColor(0xfff8cf82);p.setAlpha(Math.round(190*night*(1-fog*.65f)));
            for(int i=0;i<windowsX.length;i++)c.drawRect(windowsX[i],windowsY[i],windowsX[i]+.004f,windowsY[i]+.007f,p);
            c.drawRect(.703f,.29f,.705f,.68f,p);
        }
    }
    void coast(Canvas c,float night,float fog,LandscapeSeason season){
        fill(c,island,LandscapeLayers.mix(LandscapeLayers.mix(season.shore,0xff152e36,night),0xff8e9da5,fog*.35f));
        p.setColor(LandscapeLayers.mix(0xffe6dfce,0xff4c6374,night));
        c.drawRect(.151f,.51f,.189f,.65f,p);
        p.setColor(LandscapeLayers.mix(0xffad5c50,0xff394452,night));
        c.drawRect(.151f,.552f,.189f,.575f,p);
        fill(c,roof,LandscapeLayers.mix(0xff6c4a46,0xff25394a,night));
        p.setColor(0xfffbd699);p.setAlpha(Math.round(220*night*(1-fog*.6f)));
        c.drawRect(.16f,.515f,.18f,.535f,p);
        if(season==LandscapeSeason.WINTER){
            p.setColor(LandscapeLayers.mix(0xffdce7eb,0xff6b8291,night));
            c.drawRect(.15f,.647f,.19f,.652f,p);
        }
    }
}
