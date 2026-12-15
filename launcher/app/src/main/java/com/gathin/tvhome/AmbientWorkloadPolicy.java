package com.gathin.tvhome;

/** Secondary visual detail budgets and condition polling; primary scene objects are unchanged. */
final class AmbientWorkloadPolicy {
    private AmbientWorkloadPolicy(){}
    static int optionalCount(int count,int tier){
        if(count<=0)return 0;
        int divisor=tier>=4?3:tier>=3?2:1;
        return count/divisor+(count%divisor==0?0:1);
    }
    static int pollMs(boolean motion,boolean benchmark){
        return motion||benchmark?5000:60000;
    }
}
