package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Random;

/** Original stylized silhouettes, not photo assets or exact geographic models. */
final class ScenicBackdrops {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path city=new Path(),tower=new Path(),island=new Path(),roof=new Path();
    private final Path fortress=new Path(),spire=new Path(),dome=new Path(),bridge=new Path(),towerFacet=new Path();
    private final boolean weak;
    private final float[] buildingHeights;
    private final float[] windowsX,windowsY;
    ScenicBackdrops(boolean weak){
        this.weak=weak;
        Random rng=new Random(781);
        city.moveTo(0,.73f);
        int blocks=CityLighting.blocks(weak);
        buildingHeights=new float[blocks];
        for(int i=0;i<blocks;i++){
            float x=(float)i/blocks,w=1f/blocks,h=.035f+rng.nextFloat()*.09f;
            buildingHeights[i]=h;
            city.lineTo(x,.69f);city.lineTo(x,.69f-h);
            city.lineTo(x+w*.82f,.69f-h);city.lineTo(x+w*.82f,.69f);
        }
        city.lineTo(1,.73f);city.close();
        // Architectural reference to Lakhta Center, intentionally stylized.
        tower.moveTo(.68f,.70f);tower.lineTo(.675f,.39f);tower.lineTo(.704f,.20f);
        tower.lineTo(.72f,.42f);tower.lineTo(.737f,.70f);tower.close();
        towerFacet.moveTo(.704f,.20f);towerFacet.lineTo(.702f,.48f);towerFacet.lineTo(.737f,.70f);
        towerFacet.lineTo(.712f,.70f);towerFacet.close();
        // Artistic composition, not a geographically accurate panorama.
        // Peter and Paul fortress silhouette and tall cathedral spire.
        fortress.moveTo(.04f,.69f);fortress.lineTo(.04f,.62f);fortress.lineTo(.065f,.60f);
        fortress.lineTo(.09f,.62f);fortress.lineTo(.24f,.62f);fortress.lineTo(.265f,.60f);
        fortress.lineTo(.29f,.62f);fortress.lineTo(.29f,.69f);fortress.close();
        spire.moveTo(.145f,.64f);spire.lineTo(.145f,.51f);spire.lineTo(.157f,.48f);
        spire.lineTo(.157f,.45f);spire.lineTo(.165f,.42f);spire.lineTo(.165f,.39f);
        spire.lineTo(.171f,.37f);spire.lineTo(.174f,.27f);spire.lineTo(.177f,.37f);
        spire.lineTo(.183f,.39f);spire.lineTo(.183f,.42f);spire.lineTo(.191f,.45f);
        spire.lineTo(.191f,.48f);spire.lineTo(.203f,.51f);spire.lineTo(.203f,.64f);spire.close();
        // St Isaac-inspired drum, dome and lantern.
        dome.moveTo(.37f,.55f);dome.lineTo(.37f,.51f);
        dome.cubicTo(.373f,.46f,.394f,.435f,.42f,.43f);
        dome.lineTo(.42f,.408f);dome.lineTo(.432f,.408f);dome.lineTo(.432f,.43f);
        dome.cubicTo(.458f,.435f,.479f,.46f,.482f,.51f);dome.lineTo(.482f,.55f);dome.close();
        // Stylized openwork river bridge; silhouette is part of the reflected scenery.
        bridge.moveTo(.49f,.69f);bridge.quadTo(.55f,.645f,.60f,.69f);
        bridge.quadTo(.65f,.645f,.71f,.69f);bridge.quadTo(.76f,.645f,.82f,.69f);
        island.moveTo(0,.75f);island.lineTo(0,.62f);island.cubicTo(.12f,.58f,.24f,.65f,.35f,.69f);
        island.lineTo(.47f,.75f);island.close();
        roof.moveTo(.142f,.51f);roof.lineTo(.17f,.48f);roof.lineTo(.198f,.51f);roof.close();
        int n=weak?12:32;windowsX=new float[n];windowsY=new float[n];
        for(int i=0;i<n;i++){
            int block=i%blocks;
            windowsX[i]=(block+.12f+rng.nextFloat()*.55f)/blocks;
            windowsY[i]=.69f-buildingHeights[block]*(.18f+.65f*rng.nextFloat());
        }
    }
    private void fill(Canvas c,Path path,int color){p.setColor(color);c.drawPath(path,p);}
    private void rect(Canvas c,int color,float l,float t,float r,float b){
        p.setColor(color);c.drawRect(l,t,r,b,p);
    }
    private static int shade(int day,int dark,float night,float fog){
        return LandscapeLayers.mix(LandscapeLayers.mix(day,dark,night),0xff8c9ca6,fog*.32f);
    }
    void city(Canvas c,float night,float fog,LandscapeSeason season){
        int body=shade(0xff87939b,0xff142638,night,fog);
        int stone=shade(0xffbead92,0xff263344,night,fog);
        int roofColor=shade(0xff566b70,0xff182c3d,night,fog);
        int gold=shade(0xffd5b66b,0xff6a573c,night,fog);
        fill(c,city,body);
        if(!weak){
            for(int i=0;i<buildingHeights.length;i++){
                float x=(float)i/buildingHeights.length,w=.82f/buildingHeights.length;
                float top=.69f-buildingHeights[i];
                rect(c,shade(i%2==0?0xffa49f91:0xff7c9498,0xff1a2c3b,night,fog),x,top,x+w,.69f);
                rect(c,roofColor,x,top,x+w,top+.004f);
            }
        }
        fill(c,tower,shade(0xff86a4b4,0xff233a50,night,fog));
        fill(c,towerFacet,shade(0xffb0c5d0,0xff324d65,night,fog));
        fill(c,fortress,shade(0xffb07f65,0xff352e35,night,fog));
        fill(c,spire,stone);
        rect(c,gold,.171f,.37f,.177f,.43f);
        rect(c,roofColor,.146f,.51f,.202f,.517f);
        rect(c,stone,.34f,.57f,.51f,.69f);
        rect(c,stone,.37f,.52f,.482f,.57f);
        fill(c,dome,gold);
        rect(c,roofColor,.335f,.565f,.515f,.575f);
        for(int i=0;i<(weak?4:8);i++){
            float x=.35f+i*.145f/(weak?3:7);
            rect(c,shade(0xffd0c1a8,0xff394452,night,fog),x,.58f,x+.007f,.675f);
        }
        if(!weak){
            for(int i=0;i<7;i++){
                float x=.38f+i*.0145f;
                rect(c,roofColor,x,.531f,x+.003f,.549f);
            }
            p.setColor(roofColor);p.setStrokeWidth(.003f);p.setStyle(Paint.Style.STROKE);
            c.drawPath(bridge,p);p.setStyle(Paint.Style.FILL);
        }
        rect(c,roofColor,0,.692f,1,.704f);
        rect(c,shade(0xff989084,0xff273b4d,night,fog),0,.704f,1,.73f);
        if(season==LandscapeSeason.WINTER){
            rect(c,shade(0xffd4e0e5,0xff64798c,night,fog),0,.700f,1,.705f);
        }
        int alpha=CityLighting.alpha(night,fog);
        if(alpha>0){
            p.setColor(0xfff8cf82);p.setAlpha(alpha);
            for(int i=0;i<windowsX.length;i++)c.drawRect(windowsX[i],windowsY[i],windowsX[i]+.0035f,windowsY[i]+.006f,p);
            c.drawRect(.172f,.38f,.176f,.48f,p);
            c.drawRect(.703f,.30f,.705f,.68f,p);
            for(int i=0;i<(weak?3:7);i++){
                float x=.35f+i*.14f/(weak?2:6);
                c.drawRect(x,.595f,x+.004f,.651f,p);
            }
            for(int i=0;i<CityLighting.lamps(weak);i++){
                float x=(i+.5f)/CityLighting.lamps(weak);
                c.drawOval(x-.0025f,.688f,x+.0025f,.695f,p);
            }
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
