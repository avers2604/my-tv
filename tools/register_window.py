#!/usr/bin/env python3
"""Register a fixed garden view and conservative seasonal/nature masks."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SOURCE = '0e455795b11bc77e052f696a3963ed186bf2975a1abe1739cf5a82a3fc0ae545'
BASE = 'b1ce82774e250dc90d416e192150fc20af590276b41e093d8b440073914220fc'
SIZES = {'full': (1600, 900), 'lite': (960, 540)}
NATURE = {'full': (320, 180), 'lite': (160, 90)}


def sha(data):
    return hashlib.sha256(data).hexdigest()


def pinned(path, limit, expected):
    with path.open('rb') as f:
        data = f.read(limit+1)
    if len(data)>limit or sha(data)!=expected:
        raise ValueError('unregistered input')
    return data


def smooth(lo, hi, value):
    t=np.clip((value-lo)/(hi-lo),0,1)
    return t*t*(3-2*t)


def polygon(size, points):
    w,h=size
    im=Image.new('L',size)
    ImageDraw.Draw(im).polygon([(round(x*w),round(y*h)) for x,y in points],fill=255)
    return np.asarray(im.filter(ImageFilter.GaussianBlur(2)),dtype=np.float32)/255


def masks(master):
    w,h=master.size
    r,g,b=np.asarray(master,dtype=np.float32).transpose(2,0,1)
    y,x=np.ogrid[:h,:w];x=(x+.5)/w;y=(y+.5)/h
    edge=smooth(.018,.035,np.minimum(np.minimum(x,1-x),np.minimum(y,1-y)))
    # Exclude pale flowers, birch trunks and blue-gray sky from the vegetation mask.
    green=smooth(7,28,g-b)*smooth(-14,4,g-r)*smooth(22,65,g)
    red_region=polygon(master.size,[(.62,.49),(.77,.49),(.82,.77),(.66,.79),(.62,.68)])
    red=red_region*smooth(10,38,r-b)*smooth(8,28,r-g)*.65
    vegetation=np.maximum(green,red)*edge
    # Snow permissions are limited to the visible lawn, not the flowers or tree canopy.
    lawn=polygon(master.size,[(.235,1),(.232,.88),(.27,.83),(.39,.82),(.51,.815),(.65,.82),(.80,.84),(1,.85),(1,1)])
    snow=lawn*smooth(9,31,g-b)*smooth(-12,3,g-r)*smooth(24,60,g)*edge
    # Sky must be both in the opening and sufficiently blue-gray. Erode the foliage boundary.
    opening=polygon(master.size,[(.37,0),(.72,0),(.71,.34),(.68,.47),(.47,.53),(.43,.39),(.39,.25)])
    sky=opening*smooth(115,170,np.minimum(np.minimum(r,g),b))*smooth(-8,5,b-g)*smooth(-10,0,b-r)
    sky=Image.fromarray(np.uint8(np.rint(sky*255)),'L').filter(ImageFilter.MinFilter(9)).filter(ImageFilter.GaussianBlur(1.5))
    leaves=green*edge*(1-smooth(.40,.58,y))*np.maximum(1-smooth(.37,.45,x),smooth(.70,.80,x))
    # Quantize only permission weights, not the original photograph.
    def channel(a):
        return Image.fromarray(np.uint8(np.clip(np.rint(a*255/4)*4,0,255)),'L')
    zero=Image.new('L',master.size)
    return Image.merge('RGB',(channel(vegetation),channel(snow),zero)),Image.merge('RGB',(sky,channel(leaves),zero))


def encode(im,lossless,cap):
    buf=BytesIO();im.save(buf,'WEBP',lossless=lossless,quality=92,method=6,exact=True)
    data=buf.getvalue()
    if not 0<len(data)<=cap:
        raise ValueError('asset budget')
    return data


def build(source,base,output):
    raw=pinned(source,8*1024*1024,SOURCE);prior=pinned(base,8*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        if im.size!=(1672,941) or getattr(im,'n_frames',1)!=1: raise ValueError('source geometry')
        full=im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    season,nature=masks(full)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=104 or len(set(z.namelist()))!=104: raise ValueError('invalid prior pack')
        entries={n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        master=encode(full.resize(size,Image.Resampling.LANCZOS),False,1024*1024);digest=sha(master)
        for path,data in ((f'photo-registered-v2/{q}/window.webp',master),
                          (f'photo-season-test/{q}/window-{digest}-mask.webp',encode(season.resize(size,Image.Resampling.BOX),True,1024*1024)),
                          (f'photo-nature-test/{q}/window-{digest}-nature.webp',encode(nature.resize(NATURE[q],Image.Resampling.BOX),True,256*1024))):
            name='mytv-photo/'+path
            if name in entries: raise ValueError('duplicate asset')
            entries[name]=data;entries[name+'.sha256']=(sha(data)+'\n').encode('ascii')
            print(q,path,len(data),sha(data))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,16,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2


if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):p.add_argument(key,type=Path)
    a=p.parse_args();print('WebPs:',build(a.source,a.base,a.output))
