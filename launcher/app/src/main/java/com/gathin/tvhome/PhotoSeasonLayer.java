package com.gathin.tvhome;

/** Registered author-painted layer. Alpha is capped by the existing seasonal permission mask. */
final class PhotoSeasonLayer {
    private PhotoSeasonLayer(){}
    static int apply(String scene,int season,int base,int mask,int layer,float x,float y){
        return apply(scene,season,base,mask,layer,x,y,false,false);
    }
    private static int apply(String scene,int season,int base,int mask,int layer,float x,float y,boolean registeredCity,boolean registeredLake){
        boolean reflection=registeredLake&&x>.35f&&x<.985f&&y>.53f&&y<.66f;
        if(season<1||season>4||!PhotoSeasonPixels.supports(scene)
                ||!Float.isFinite(x)||!Float.isFinite(y)
                ||(registeredCity?!RegisteredCitySeason.allows(x,y):PhotoSeasonPixels.protectedPixel(scene,x,y)&&!reflection))return base;
        int vegetation=(mask>>>16)&255,snow=(mask>>>8)&255;
        int allowed=(season==4?Math.max(vegetation,snow):vegetation)*(mask>>>24)/255;
        int opacity=Math.min(reflection?Math.min(160,allowed):allowed,layer>>>24);
        if(opacity==0)return base;
        return (base&0xff000000)|(mix((base>>>16)&255,(layer>>>16)&255,opacity)<<16)
            |(mix((base>>>8)&255,(layer>>>8)&255,opacity)<<8)|mix(base&255,layer&255,opacity);
    }
    private static int mix(int a,int b,int opacity){return (a*(255-opacity)+b*opacity+127)/255;}
    static void blendBand(String scene,int season,int[] pixels,int[] mask,int[] layer,
                          int width,int height,int start,int rows){
        blendBand(scene,season,pixels,mask,layer,width,height,start,rows,null);
    }
    static void blendBand(String scene,int season,int[] pixels,int[] mask,int[] layer,
                          int width,int height,int start,int rows,String masterDigest){
        if(!PhotoSeasonPixels.supports(scene)||season<1||season>4||width<1||width>1600||height<1||height>900
                ||rows<1||rows>8||start<0||start>height-rows||pixels==null||mask==null||layer==null
                ||pixels==mask||pixels==layer||mask==layer)throw new IllegalArgumentException("season layer band");
        int capacity=width*Math.min(8,height);
        if(pixels.length!=capacity||mask.length!=capacity||layer.length!=capacity)
            throw new IllegalArgumentException("season layer capacity");
        boolean registeredCity=RegisteredCitySeason.matches(scene,masterDigest,width,height);
        boolean registeredLake=season>=3&&"lake".equals(scene)&&(
            width==1600&&height==900&&"f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a".equals(masterDigest)
            ||width==960&&height==540&&"bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24".equals(masterDigest));
        for(int y=0;y<rows;y++)for(int x=0;x<width;x++){
            int k=y*width+x;
            pixels[k]=apply(scene,season,pixels[k],mask[k],layer[k],(x+.5f)/width,(start+y+.5f)/height,registeredCity,registeredLake);
        }
    }
}
