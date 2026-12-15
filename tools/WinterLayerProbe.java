package com.gathin.tvhome;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
public final class WinterLayerProbe {
    public static void main(String[] args)throws Exception{
        long all=0, protectedCount=0, changed=0;
        File root=new File(args[0]);
        for(String q:new String[]{"full","lite"}){
            BufferedImage base=ImageIO.read(new File(root,q+"-base.png"));
            BufferedImage mask=ImageIO.read(new File(root,q+"-mask.png"));
            BufferedImage patch=ImageIO.read(new File(root,q+"-patch.png"));
            int w=base.getWidth(),h=base.getHeight(),cap=w*8;
            if(mask.getWidth()!=w||mask.getHeight()!=h||patch.getWidth()!=w||patch.getHeight()!=h)throw new AssertionError("dimensions");
            int[] p=new int[cap],m=new int[cap],l=new int[cap];
            BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<h;y+=8){
                int rows=Math.min(8,h-y),n=w*rows;
                Arrays.fill(p,0x12345678);
                base.getRGB(0,y,w,rows,p,0,w);mask.getRGB(0,y,w,rows,m,0,w);patch.getRGB(0,y,w,rows,l,0,w);
                PhotoSeasonLayer.blendBand("lake",4,p,m,l,w,h,y,rows);
                for(int k=0;k<n;k++){
                    int x=k%w,yy=y+k/w,b=base.getRGB(x,yy),mp=m[k],lp=l[k];
                    float u=(x+.5f)/w,v=(yy+.5f)/h;
                    boolean protect=u<=.015f||u>=.985f||v<=.015f||v>=.985f||(u>=.27f&&v>=.53f);
                    int allowed=protect?0:Math.max((mp>>>16)&255,(mp>>>8)&255)*(mp>>>24)/255;
                    if((lp>>>24)>allowed)throw new AssertionError("layer alpha out of bounds");
                    if(allowed==0){if(p[k]!=b)throw new AssertionError("protected pixel changed");protectedCount++;}
                    if((p[k]>>>24)!=(b>>>24))throw new AssertionError("base alpha changed");
                    if(p[k]!=b)changed++;
                    all++;
                }
                for(int k=n;k<cap;k++)if(p[k]!=0x12345678)throw new AssertionError("tail changed");
                out.setRGB(0,y,w,rows,p,0,w);
            }
            ImageIO.write(out,"PNG",new File(root,q+"-result.png"));
        }
        if(changed==0)throw new AssertionError("empty effect");
        System.out.printf("pixels=%d protected=%d changed=%d%n",all,protectedCount,changed);
    }
}
