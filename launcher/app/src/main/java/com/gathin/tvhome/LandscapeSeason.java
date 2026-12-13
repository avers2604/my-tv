package com.gathin.tvhome;

import java.time.*;

/** Artistic seasonal palette, not a claim about actual snow cover or vegetation. */
enum LandscapeSeason {
    NEUTRAL(0xff55756f,0xff36574d,0xff253e38,0),
    SPRING(0xff77958b,0xff507c4b,0xff416743,0),
    SUMMER(0xff627e72,0xff365d43,0xff244c35,0),
    AUTUMN(0xff99876c,0xff8a623a,0xff654b32,0),
    WINTER(0xffa6bdc9,0xff667f80,0xff3f5b5c,0.8f);
    final int distant,shore,tree;
    final float snow;
    LandscapeSeason(int distant,int shore,int tree,float snow){
        this.distant=distant;this.shore=shore;this.tree=tree;this.snow=snow;
    }
    static LandscapeSeason at(double latitude,int month){
        if(!Double.isFinite(latitude)||Math.abs(latitude)>90||Math.abs(latitude)<23.5||month<1||month>12)return NEUTRAL;
        int m=latitude<0?(month+5)%12+1:month;
        if(m==12||m<=2)return WINTER;
        if(m<=5)return SPRING;
        if(m<=8)return SUMMER;
        return AUTUMN;
    }
    static int month(Instant instant,String zone,ZoneId fallback){
        ZoneId selected=fallback;
        if(zone!=null&&!zone.isEmpty()){
            try{selected=ZoneId.of(zone);}catch(DateTimeException ignored){}
        }
        return instant.atZone(selected).getMonthValue();
    }
    static int treeCount(boolean weak){return weak?6:18;}
}
