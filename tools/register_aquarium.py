#!/usr/bin/env python3
"""Append clean aquarium v2 to the pinned PHOTO-17a kit; reuse existing sprites."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
from PIL import Image

SOURCE = 'ef4f0b3874fd55171511d5d0997e2730a3eb36191df8a696deeeb843159d5bb5'
BASE = '8bf413c5d337e4b755253c1b0f40f5ddf15c6dd9d8feffb17777d2fa5d6bfcec'
SIZES = {'full': (1600, 900), 'lite': (960, 540)}

def sha(data):
    return hashlib.sha256(data).hexdigest()

def pinned(path, limit, expected):
    with path.open('rb') as f:
        data=f.read(limit+1)
    if len(data)>limit or sha(data)!=expected:
        raise ValueError('unregistered source')
    return data

def build(source, base, output):
    raw=pinned(source,8*1024*1024,SOURCE)
    prior=pinned(base,8*1024*1024,BASE)
    with Image.open(BytesIO(raw)) as im:
        if im.size!=(1670,941) or getattr(im,'n_frames',1)!=1:
            raise ValueError('unexpected source geometry')
        full=im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=84 or len(set(z.namelist()))!=84:
            raise ValueError('invalid base archive')
        entries={n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        buf=BytesIO()
        full.resize(size,Image.Resampling.LANCZOS).save(buf,'WEBP',quality=92,method=6,exact=True)
        data=buf.getvalue()
        if not 0<len(data)<=1024*1024:
            raise ValueError('texture exceeds budget')
        path=f'mytv-photo/photo-registered-v2/{q}/aquarium.webp'
        if path in entries:
            raise ValueError('duplicate aquarium asset')
        entries[path]=data
        entries[path+'.sha256']=(sha(data)+'\n').encode('ascii')
        print(q,sha(data),len(data))
    with zipfile.ZipFile(output,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,data in sorted(entries.items()):
            info=zipfile.ZipInfo(name,(2026,12,16,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;z.writestr(info,data)
    return len(entries)//2

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('source','base','output'):
        p.add_argument(key,type=Path)
    a=p.parse_args();print('WebPs:',build(a.source,a.base,a.output))
