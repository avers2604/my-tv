#!/usr/bin/env python3
"""Register a fixed synthetic space master without altering the preceding kit."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile
from PIL import Image

SOURCE = '15d0366188202681b03f3f0585d3c7433327c245429e2a539fa396fc4dcde9e9'
BASE = '0aa646096ef6b1cddfd5c68fda8130da52f75ece217fa279062eda07b5d064de'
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
        if im.size!=(1671,941) or getattr(im,'n_frames',1)!=1:
            raise ValueError('unexpected source geometry')
        full = im.convert('RGB').resize(SIZES['full'],Image.Resampling.LANCZOS)
    with zipfile.ZipFile(BytesIO(prior)) as z:
        if len(z.namelist())!=72 or len(set(z.namelist()))!=72:
            raise ValueError('invalid base archive')
        entries={n:z.read(n) for n in z.namelist()}
    for q,size in SIZES.items():
        buf=BytesIO()
        full.resize(size,Image.Resampling.LANCZOS).save(buf,'WEBP',quality=92,method=6,exact=True)
        data=buf.getvalue()
        if not 0<len(data)<=1024*1024:
            raise ValueError('texture exceeds budget')
        path=f'mytv-photo/photo-registered-v2/{q}/space.webp'
        if path in entries:
            raise ValueError('duplicate space asset')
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
