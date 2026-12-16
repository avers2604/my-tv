#!/usr/bin/env python3
"""Extract a second candidate plant sprite from the exact clean aquarium master."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SOURCE = 'ef4f0b3874fd55171511d5d0997e2730a3eb36191df8a696deeeb843159d5bb5'
BASE = '1a94820db1812a8e8cce2b9ba1ff096d25ec8dcea2061de715cad0afd03c4539'

def sha(data):
    return hashlib.sha256(data).hexdigest()

def pinned(path, limit, expected):
    with path.open('rb') as f:
        data=f.read(limit+1)
    if len(data)>limit or sha(data)!=expected:
        raise ValueError('unregistered input')
    return data

def smooth(lo,hi,value):
    t=np.clip((value-lo)/(hi-lo),0,1)
    return t*t*(3-2*t)

def plant(im):
    if im.size!=(1670,941):
        raise ValueError('source geometry')
    im=im.convert('RGB').crop((990,140,1320,675))
    a=np.asarray(im,dtype=np.float32)
    r,g,b=a.transpose(2,0,1)
    region=Image.new('L',im.size)
    ImageDraw.Draw(region).polygon([(13,130),(70,74),(145,43),(280,0),(300,70),(326,180),(330,339),(272,407),(212,448),(172,490),(151,527),(109,530),(93,467),(42,387),(9,330)],fill=255)
    alpha=smooth(7,28,g-b)*smooth(-5,12,g-r)*smooth(13,40,g)*np.asarray(region.filter(ImageFilter.GaussianBlur(1.5)))/255
    rgba=np.dstack((a.astype(np.uint8),np.rint(alpha*255).astype(np.uint8)))
    rgba[rgba[:,:,3]==0]=0
    cut=Image.fromarray(rgba,'RGBA')
    # Match the existing 1:2 sprite contract, retain aspect and anchor the visible stem near the bottom.
    cut.thumbnail((120,246),Image.Resampling.LANCZOS)
    full=Image.new('RGBA',(128,256))
    full.alpha_composite(cut,((128-cut.width)//2,252-cut.height))
    # Reserve a transparent margin even after the Lite resampling.
    pixels=np.array(full);pixels[:4,:,3]=pixels[-4:,:,3]=0;pixels[:,:4,3]=pixels[:,-4:,3]=0
    pixels[pixels[:,:,3]==0]=0
    return Image.fromarray(pixels,'RGBA')

def build(source,base,output):
    raw=pinned(source,8*1024*1024,SOURCE)
    prior=pinned(base,8*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        full=plant(im)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=100 or len(set(z.namelist()))!=100:
            raise ValueError('unexpected prior archive')
        entries={n:z.read(n) for n in z.namelist()}
    for q,im in [('full',full),('lite',full.resize((64,128),Image.Resampling.BOX))]:
        buf=BytesIO();im.save(buf,'WEBP',lossless=True,exact=True,method=6);data=buf.getvalue()
        if not 0<len(data)<=256*1024: raise ValueError('sprite budget')
        name=f'mytv-photo/photo-registered-v2/{q}/plant-grass.webp'
        if name in entries: raise ValueError('duplicate sprite')
        entries[name]=data;entries[name+'.sha256']=(sha(data)+'\n').encode('ascii')
        print(q,sha(data),len(data))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,16,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):p.add_argument(key,type=Path)
    a=p.parse_args();print('WebPs:',build(a.source,a.base,a.output))
