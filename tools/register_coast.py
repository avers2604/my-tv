#!/usr/bin/env python3
"""Register a fixed synthetic coastal sunset, preserving the previous test kit."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SOURCE = 'c5c3adb7b3458e6a39e8300058bfd536b1de93bd15c0d89314fb79d6185f1062'
BASE = '9c87f8ff207feb794a7eed3058860d6dd3792cc6658faf349388e68d18831313'
SIZES = {'full': (1600, 900), 'lite': (960, 540)}
NATURE = {'full': (320, 180), 'lite': (160, 90)}

def sha(data):
    return hashlib.sha256(data).hexdigest()

def pinned(path, limit, expected):
    with path.open('rb') as f:
        data = f.read(limit+1)
    if len(data)>limit or sha(data)!=expected:
        raise ValueError('unregistered source')
    return data

def region(size, points):
    w,h=size
    im=Image.new('L',size)
    ImageDraw.Draw(im).polygon([(round(x*w),round(y*h)) for x,y in points],fill=255)
    return im.filter(ImageFilter.MinFilter(13)).filter(ImageFilter.GaussianBlur(2))

def sky_mask(size):
    # Conservative clear sky region, excluding pine canopy, horizon and baked sun.
    im=region(size,[(.46,0),(1,0),(1,.34),(.88,.34),(.87,.29),(.73,.29),(.72,.42),(.37,.42),(.37,.35),(.46,.20)])
    return Image.merge('RGB',(im,Image.new('L',size),Image.new('L',size)))

def encode(im, lossless, cap):
    buf=BytesIO()
    im.save(buf,'WEBP',lossless=lossless,quality=92,method=6,exact=True)
    data=buf.getvalue()
    if not 0<len(data)<=cap:
        raise ValueError('texture exceeds budget')
    return data

def build(source,base,output):
    raw=pinned(source,8*1024*1024,SOURCE)
    prior=pinned(base,5*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        if im.size!=(1671,941) or getattr(im,'n_frames',1)!=1:
            raise ValueError('unexpected master geometry')
        full=im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    sky=sky_mask(full.size)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=60 or len(set(z.namelist()))!=60:
            raise ValueError('invalid base archive')
        entries={n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        master=encode(full.resize(size,Image.Resampling.LANCZOS),False,1024*1024)
        digest=sha(master)
        mask=encode(sky.resize(NATURE[q],Image.Resampling.BOX),True,256*1024)
        for name,data in ((f'photo-registered-v2/{q}/coast.webp',master),(f'photo-nature-test/{q}/coast-{digest}-nature.webp',mask)):
            path='mytv-photo/'+name
            if path in entries:
                raise ValueError('duplicate coast entry')
            entries[path]=data
            entries[path+'.sha256']=(sha(data)+'\n').encode('ascii')
        print(q,digest,len(master),len(mask))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):
        p.add_argument(key,type=Path)
    a=p.parse_args();print('WebPs:',build(a.source,a.base,a.output))
