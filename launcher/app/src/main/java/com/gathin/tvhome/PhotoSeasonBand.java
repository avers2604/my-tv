package com.gathin.tvhome;

/** Worker-owned authored-layer compositor. Resolve column bounds once per image. */
final class PhotoSeasonBand {
    private final int width,height,capacity,mode,left,right,lakeEnd,reflectionStart,
        coastLeft,coastRight,cityLeft,cityEnd,cityRight;
    private final boolean winter,reflection;
    PhotoSeasonBand(String scene,int season,int width,int height,String digest){
        if(!PhotoSeasonPixels.supports(scene)||season<1||season>4||width<1||width>1600||height<1||height>900)
            throw new IllegalArgumentException("season layer dimensions");
        this.width=width;this.height=height;capacity=width*Math.min(8,height);
        winter=season==4;
        mode=RegisteredCitySeason.matches(scene,digest,width,height)?4:
            "lake".equals(scene)?1:"city".equals(scene)?2:"coast".equals(scene)?3:0;
        reflection=mode==1&&season>=3&&(
            width==1600&&height==900&&"f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a".equals(digest)
            ||width==960&&height==540&&"bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24".equals(digest));
        left=first(.015f,true);right=first(.985f,false);
        lakeEnd=first(.27f,false);reflectionStart=first(.35f,true);
        coastLeft=first(.40f,false);coastRight=first(.88f,true);
        cityLeft=first(.12f,true);cityEnd=first(.24f,false);cityRight=first(.82f,true);
    }
    // Use the original float pixel-center expression, including exact boundary equality.
    private int first(float threshold,boolean strict){
        int lo=0,hi=width;
        while(lo<hi){int mid=(lo+hi)>>>1;float x=(mid+.5f)/width;
            if(strict?x>threshold:x>=threshold)hi=mid;else lo=mid+1;}
        return lo;
    }
    void blend(int[] pixels,int[] mask,int[] layer,int start,int rows){
        if(rows<1||rows>8||start<0||start>height-rows||pixels==null||mask==null||layer==null
                ||pixels==mask||pixels==layer||mask==layer||pixels.length!=capacity||mask.length!=capacity||layer.length!=capacity)
            throw new IllegalArgumentException("season layer band");
        for(int y=0;y<rows;y++){
            float yy=(start+y+.5f)/height;int offset=y*width;
            if(yy<=.015f||yy>=.985f)continue;
            switch(mode){
                case 4:
                    if(yy>.667f&&yy<.735f)range(pixels,mask,layer,offset,cityRight,right,255);
                    if(yy>.715f&&yy<.735f)range(pixels,mask,layer,offset,cityLeft,cityEnd,255);
                    break;
                case 1:
                    if(yy>=.53f){
                        range(pixels,mask,layer,offset,left,lakeEnd,255);
                        if(reflection&&yy>.53f&&yy<.66f)range(pixels,mask,layer,offset,reflectionStart,right,160);
                    }else range(pixels,mask,layer,offset,left,right,255);
                    break;
                case 2:
                    if(yy<.59f)range(pixels,mask,layer,offset,left,right,255);
                    break;
                case 3:
                    if(yy>=.46f&&yy<=.76f){
                        range(pixels,mask,layer,offset,left,coastLeft,255);
                        range(pixels,mask,layer,offset,coastRight,right,255);
                    }else range(pixels,mask,layer,offset,left,right,255);
                    break;
                default:range(pixels,mask,layer,offset,left,right,255);
            }
        }
    }
    private void range(int[] pixels,int[] mask,int[] layer,int offset,int from,int to,int cap){
        for(int k=offset+from;k<offset+to;k++){
            int top=layer[k],alpha=top>>>24;
            if(alpha==0)continue;
            int m=mask[k],veg=(m>>>16)&255;
            int allowed=(winter?Math.max(veg,(m>>>8)&255):veg)*(m>>>24)/255;
            int opacity=Math.min(Math.min(cap,allowed),alpha);
            if(opacity==0)continue;
            int base=pixels[k];
            pixels[k]=(base&0xff000000)|(mix((base>>>16)&255,(top>>>16)&255,opacity)<<16)
                |(mix((base>>>8)&255,(top>>>8)&255,opacity)<<8)|mix(base&255,top&255,opacity);
        }
    }
    private static int mix(int a,int b,int opacity){return (a*(255-opacity)+b*opacity+127)/255;}
}
