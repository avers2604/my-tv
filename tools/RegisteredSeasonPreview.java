package com.gathin.tvhome;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Offline visual QA using the exact production pixel kernel, no Android dependencies. */
public final class RegisteredSeasonPreview {
    private static boolean protectedPixel(String scene,float x,float y){
        if(x<=.015f||x>=.985f||y<=.015f||y>=.985f)return true;
        if("lake".equals(scene))return x>=.27f&&y>=.53f;
        if("city".equals(scene))return y>=.59f;
        return "coast".equals(scene)&&x>=.40f&&x<=.88f&&y>=.46f&&y<=.76f;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2||!PhotoSeasonPixels.supports(args[0]))throw new IllegalArgumentException("scene and prepared PNG directory required");
        String scene=args[0];File directory=new File(args[1]);
        long total=0,unchanged=0;
        for(String profile:new String[]{"full","lite"}){
            int w=profile.equals("full")?1600:960,h=profile.equals("full")?900:540;
            BufferedImage base=ImageIO.read(new File(directory,profile+"-base.png"));
            BufferedImage mask=ImageIO.read(new File(directory,profile+"-mask.png"));
            if(base==null||mask==null||base.getWidth()!=w||base.getHeight()!=h||mask.getWidth()!=w||mask.getHeight()!=h)
                throw new IllegalArgumentException("incorrect input dimensions");
            for(int season=1;season<=4;season++){
                BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                long changed=0;
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int input=base.getRGB(x,y),weight=mask.getRGB(x,y);
                    float u=(x+.5f)/w,v=(y+.5f)/h;
                    int output=PhotoSeasonPixels.apply(scene,season,input,weight,u,v);
                    int a=weight>>>24,veg=((weight>>>16)&255)*a/255,snow=((weight>>>8)&255)*a/255;
                    if(protectedPixel(scene,u,v)||(veg==0&&(snow==0||season!=4))){
                        if(output!=input)throw new AssertionError("protected pixel changed at "+x+","+y);
                        unchanged++;
                    }
                    if(output!=input)changed++;
                    if((input>>>24)!=(output>>>24))throw new AssertionError("alpha changed");
                    result.setRGB(x,y,output);total++;
                }
                if(changed==0)throw new AssertionError("empty seasonal effect: "+profile+" "+season);
                File out=new File(directory,profile+"-"+season+".png");
                if(!ImageIO.write(result,"PNG",out))throw new IllegalStateException("PNG writer unavailable");
                System.out.println(profile+" season="+season+" changed="+changed);
            }
        }
        System.out.println("graded="+total+" protected="+unchanged);
    }
}
