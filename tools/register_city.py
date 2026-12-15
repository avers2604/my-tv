#!/usr/bin/env python3
"""Create a registered Lakhta panorama and sky mask; preserve the prior test kit."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SOURCE = 'e0227e723d04e743cd515a222ffdf97ae2b6dc11a27b3f96295a3961451beba9'
BASE = '07a6bd253504321e2924a8df9f22453bd0542c6c23f01f1088cb2a03c64b56fa'
SIZES = {'full': (1600, 900), 'lite': (960, 540)}
NATURE = {'full': (320, 180), 'lite': (160, 90)}

def sha(data):
    return hashlib.sha256(data).hexdigest()

def read_pinned(path, cap, expected):
    with path.open('rb') as f:
        data = f.read(cap + 1)
    if len(data) > cap or sha(data) != expected:
        raise ValueError('unregistered source')
    return data

def sky_mask(size):
    # Conservative polygon around the skyline, with a separate tower exclusion.
    w, h = size
    im = Image.new('L', size)
    draw = ImageDraw.Draw(im)
    def poly(points, fill):
        draw.polygon([(round(x*w), round(y*h)) for x,y in points], fill=fill)
    poly([(0,0),(1,0),(1,.64),(.80,.64),(.76,.60),(.52,.59),(.50,.60),(.37,.60),(.36,.67),(0,.70)],255)
    poly([(.681,.065),(.696,.065),(.715,.20),(.733,.63),(.64,.63),(.65,.20)],0)
    # Erode enough to protect the skyline after low-resolution BOX resampling.
    im = im.filter(ImageFilter.MinFilter(17)).filter(ImageFilter.GaussianBlur(2))
    return Image.merge('RGB',(im,Image.new('L',size),Image.new('L',size)))

def encode(im, lossless, cap):
    out = BytesIO()
    im.save(out,'WEBP',lossless=lossless,quality=92,method=6,exact=True)
    data = out.getvalue()
    if not 0 < len(data) <= cap:
        raise ValueError('texture exceeds budget')
    return data

def build(source, base, output):
    raw = read_pinned(source,8*1024*1024,SOURCE)
    prior = read_pinned(base,5*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        if im.size != (1672,941) or getattr(im,'n_frames',1)!=1:
            raise ValueError('unexpected master geometry')
        full = im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    mask = sky_mask(full.size)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=52 or len(set(z.namelist()))!=52:
            raise ValueError('invalid base archive')
        entries = {n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        master = encode(full.resize(size,Image.Resampling.LANCZOS),False,1024*1024)
        digest = sha(master)
        sky = encode(mask.resize(NATURE[q],Image.Resampling.BOX),True,256*1024)
        for name,data in ((f'photo-registered-v2/{q}/city.webp',master),
                          (f'photo-nature-test/{q}/city-{digest}-nature.webp',sky)):
            path = 'mytv-photo/'+name
            if path in entries:
                raise ValueError('duplicate city entry')
            entries[path] = data
            entries[path+'.sha256'] = (sha(data)+'\n').encode('ascii')
        print(q,digest,len(master),len(sky))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
            z.writestr(info,data)
    return len(entries)//2

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):
        p.add_argument(key,type=Path)
    args=p.parse_args()
    print('WebPs:',build(args.source,args.base,args.output))
