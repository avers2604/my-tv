#!/usr/bin/env python3
"""Register a fixed synthetic aurora master without altering the preceding kit."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
from PIL import Image

SOURCE = 'be1c682083128b81477354c5a85158658e882377c0110e8c691fdb269d7f30e8'
BASE = 'af83f0cfb50832c4deb315c1519f0280150ee366c0d5e7a9f52fa06d9a87f687'
SIZES = {'full': (1600, 900), 'lite': (960, 540)}

def sha(data):
    return hashlib.sha256(data).hexdigest()

def pinned(path, limit, expected):
    with path.open('rb') as f:
        data = f.read(limit+1)
    if len(data)>limit or sha(data)!=expected:
        raise ValueError('unregistered source')
    return data

def build(source, base, output):
    raw = pinned(source,8*1024*1024,SOURCE)
    prior = pinned(base,6*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        if im.size!=(1672,941) or getattr(im,'n_frames',1)!=1:
            raise ValueError('unexpected source geometry')
        full = im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=68 or len(set(z.namelist()))!=68:
            raise ValueError('invalid base archive')
        entries={n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        buf=BytesIO()
        full.resize(size,Image.Resampling.LANCZOS).save(buf,'WEBP',quality=92,method=6,exact=True)
        data=buf.getvalue()
        if not 0<len(data)<=1024*1024:
            raise ValueError('texture exceeds budget')
        path=f'mytv-photo/photo-registered-v2/{q}/aurora.webp'
        if path in entries:
            raise ValueError('duplicate aurora asset')
        entries[path]=data
        entries[path+'.sha256']=(sha(data)+'\n').encode('ascii')
        print(q,sha(data),len(data))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,15,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):
        p.add_argument(key,type=Path)
    a=p.parse_args();print('WebPs:',build(a.source,a.base,a.output))
