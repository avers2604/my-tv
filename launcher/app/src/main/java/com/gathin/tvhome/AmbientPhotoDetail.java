package com.gathin.tvhome;

/** Allocation-free secondary effect budgets. Primary objects and scene clocks stay intact. */
final class AmbientPhotoDetail {
    private AmbientPhotoDetail(){}
    static boolean nature(int tier){return tier<3;}
    static boolean cloudShadows(int tier){return tier<2;}
    static boolean waterMesh(boolean weak,int tier){return tier<(weak?3:2);}
    static boolean glassMerge(boolean weak,int tier){return !weak&&tier<2;}
    static int glassLenses(boolean weak,int tier){return weak||tier>=2?0:tier==1?7:14;}
    static int waterDetails(boolean weak,int tier){return tier>=3?0:weak||tier==2?8:tier==1?16:24;}
    static int leaves(int count,boolean weak,int tier){return nature(tier)?secondary(count,weak,tier):0;}
    static int secondary(int count,boolean weak,int tier){
        if(count<=0)return 0;
        int level=weak?Math.max(0,Math.min(4,tier)-2):Math.max(0,Math.min(4,tier));
        switch(level){
            case 0:return count;
            case 1:return count-count/4;
            case 2:return count/2+count%2;
            default:return count/3+(count%3==0?0:1);
        }
    }
}
