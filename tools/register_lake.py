#!/usr/bin/env python3
"""Prepare registered lake v2 from one pinned synthetic photo and existing domestic kit."""
import argparse, hashlib, zipfile
from io import BytesIO
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
SOURCE='e3082fd4cb2d27f19fa0e652451df9d3db967c3ac7be377a4ec3924c9b0222ef'
DOMESTIC='8b3c995cc8c5637d7d781f65c604e889e2a66183bfb544241ee5e6c55b93889e'
SIZES={'full':(1600,900),'lite':(960,540)}
NATURE={'full':(320,180),'lite':(160,90)}
def sha(data): return hashlib.sha256(data).hexdigest()
def bounded(path,limit,digest):
    with path.open('rb') as f: data=f.read(limit+1)
    if len(data)>limit or sha(data)!=digest: raise ValueError('unregistered input')
    return data
def smooth(lo,hi,v):
    t=np.clip((v-lo)/(hi-lo),0,1);return t*t*(3-2*t)
def encode(img,lossless,cap):
    buf=BytesIO();img.save(buf,'WEBP',lossless=lossless,quality=92,method=6,exact=True)
    data=buf.getvalue()
    if not 0<len(data)<=cap: raise ValueError('WebP exceeds budget')
    return data
def region(size,points):
    w,h=size;im=Image.new('L',size);ImageDraw.Draw(im).polygon([(round(x*w),round(y*h)) for x,y in points],fill=255)
    return np.asarray(im.filter(ImageFilter.GaussianBlur(2)),dtype=np.float32)/255

def masks(im):
    w,h=im.size;r,g,b=np.asarray(im,dtype=np.float32).transpose(2,0,1)
    y,x=np.ogrid[:h,:w];x=(x+.5)/w;y=(y+.5)/h
    edge=smooth(.018,.035,np.minimum(np.minimum(x,1-x),np.minimum(y,1-y)))
    # Foreground left bank and distant forest, not water reflections.
    forest=region(im.size,[(0,0),(.43,0),(.43,.17),(.23,.35),(.19,.47),(0,.48)])
    distant=region(im.size,[(0,.34),(.23,.34),(.34,.35),(.49,.32),(.62,.30),(.78,.28),(1,.24),(1,.47),(0,.47)])
    bank=region(im.size,[(0,.52),(.10,.60),(.15,.72),(.245,.90),(.265,1),(0,1)])
    green=smooth(7,28,g-b)*smooth(-18,1,g-r)*smooth(20,65,g)
    veg=np.maximum.reduce([forest,distant,bank])*green*edge
    # Snow only on foreground land; keep forest tint modest and the lake unchanged.
    snow=np.maximum(bank*smooth(22,70,np.maximum(r,g))*.84,distant*green*.16)*edge
    protect=(x>=.27)&(y>=.53);veg=np.where(protect,0,veg);snow=np.where(protect,0,snow)
    season=Image.fromarray(np.uint8(np.rint(255*np.stack((veg,snow,np.zeros_like(veg)),axis=-1))))
    skyregion=region(im.size,[(0,0),(1,0),(1,.22),(.94,.19),(.85,.14),(.80,.15),(.72,.19),(.66,.23),(.60,.24),(.54,.25),(.48,.26),(.41,.27),(.34,.28),(.27,.29),(.19,.32),(0,.34)])
    sky=skyregion*smooth(-10,18,b-g)*smooth(-9,18,b-r)*smooth(85,145,b)*(1-green)
    # Include neutral bright clouds only within sky polygon; avoid pale birch trunk at left.
    sky=np.maximum(sky,skyregion*smooth(170,220,np.minimum(np.minimum(r,g),b))*(1-green)*smooth(.12,.22,x))
    skyim=Image.fromarray(np.uint8(np.rint(255*sky))).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1.5))
    leaf=forest*green*smooth(.04,.08,x)*(1-smooth(.40,.47,y))*edge
    nature=Image.merge('RGB',(skyim,Image.fromarray(np.uint8(np.rint(255*leaf))),Image.new('L',im.size)))
    return season,nature

def build(source,domestic,output):
    raw=bounded(source,8*1024*1024,SOURCE); prior=bounded(domestic,4*1024*1024,DOMESTIC)
    with Image.open(BytesIO(raw)) as im:
        if im.size!=(1672,941) or getattr(im,'n_frames',1)!=1: raise ValueError('unexpected source geometry')
        full=im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    season,nature=masks(full)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        entries={name:z.read(name) for name in z.namelist()}
    for q,size in SIZES.items():
        base=encode(full.resize(size,Image.Resampling.LANCZOS),False,1024*1024);digest=sha(base)
        print(q,digest,len(base))
        for name,data in [(f'photo-registered-v2/{q}/lake.webp',base),(f'photo-season-test/{q}/lake-{digest}-mask.webp',encode(season.resize(size,Image.Resampling.BOX),True,1024*1024)),(f'photo-nature-test/{q}/lake-{digest}-nature.webp',encode(nature.resize(NATURE[q],Image.Resampling.BOX),True,256*1024))]:
            name='mytv-photo/'+name;entries[name]=data;entries[name+'.sha256']=(sha(data)+'\n').encode('ascii')
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2
if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('source',type=Path);p.add_argument('domestic',type=Path);p.add_argument('output',type=Path);a=p.parse_args();print('WebPs:',build(a.source,a.domestic,a.output))
