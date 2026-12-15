#!/usr/bin/env python3
"""Prepare a manually aligned, mask-bounded seasonal overlay for My TV."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import numpy as np
from PIL import Image

SIZES = {'full': (1600, 900), 'lite': (960, 540)}
SCENES = ('lake', 'city', 'coast', 'window')
SEASONS = ('spring', 'summer', 'autumn', 'winter')
LIMIT = 1024 * 1024

def bounded(path, limit):
    with path.open('rb') as f:
        data = f.read(limit + 1)
    if not 0 < len(data) <= limit:
        raise ValueError(f'file exceeds budget: {path.name}')
    return data

def decode(data, size, webp=False):
    with Image.open(BytesIO(data)) as img:
        if img.size != size or getattr(img, 'n_frames', 1) != 1 or (webp and img.format != 'WEBP'):
            raise ValueError('image must be static and exactly aligned; no resize')
        return img.convert('RGBA')

def permitted(mask, scene, season):
    a = np.asarray(mask, dtype=np.uint16)
    w, h = mask.size
    y, x = np.ogrid[:h, :w]
    x = (x.astype(np.float32) + np.float32(.5)) / np.float32(w)
    y = (y.astype(np.float32) + np.float32(.5)) / np.float32(h)
    protected = (x <= .015) | (x >= .985) | (y <= .015) | (y >= .985)
    if scene == 'lake':
        protected |= (x >= .27) & (y >= .53)
    elif scene == 'city':
        protected |= y >= .59
    elif scene == 'coast':
        protected |= (x >= .40) & (x <= .88) & (y >= .46) & (y <= .76)
    weights = np.maximum(a[:,:,0], a[:,:,1]) if season == 'winter' else a[:,:,0]
    return np.where(protected, 0, weights * a[:,:,3] // 255).astype(np.uint8)

def prepare(master, mask, candidate, root, scene, season, quality):
    if scene not in SCENES or season not in SEASONS or quality not in SIZES:
        raise ValueError('unknown scene/season/quality')
    size = SIZES[quality]
    original = bounded(master, LIMIT)
    digest = hashlib.sha256(original).hexdigest()
    decode(original, size, True)
    if mask.name != f'{scene}-{digest}-mask.webp':
        raise ValueError('mask is not bound to this exact master')
    weights = bounded(mask, LIMIT)
    if hashlib.sha256(weights).hexdigest() != bounded(mask.with_name(mask.name+'.sha256'), 66).decode('ascii').strip():
        raise ValueError('mask checksum mismatch')
    m = decode(weights, size, True)
    if m.getchannel('B').getextrema()[1] != 0:
        raise ValueError('season permission mask blue channel must be zero')
    p = np.array(decode(bounded(candidate, 16*LIMIT), size))
    p[:,:,3] = np.minimum(p[:,:,3], permitted(m, scene, season))
    if not np.any(p[:,:,3]):
        raise ValueError('empty permitted overlay')
    p[p[:,:,3]==0] = 0
    buf = BytesIO()
    Image.fromarray(p, 'RGBA').save(buf, 'WEBP', lossless=True, exact=True, method=6)
    data = buf.getvalue()
    if not 0 < len(data) <= LIMIT:
        raise ValueError('layer exceeds 1 MiB runtime budget')
    folder = root/'photo-season-layer'/quality
    path = folder/f'{scene}-{digest}-{season}.webp'
    sidecar = path.with_name(path.name+'.sha256')
    if path.exists() or sidecar.exists():
        raise ValueError('layer already exists; choose a fresh output directory')
    folder.mkdir(parents=True, exist_ok=True)
    with path.open('xb') as f:
        f.write(data)
    with sidecar.open('x', encoding='ascii') as f:
        f.write(hashlib.sha256(data).hexdigest()+'\n')
    return path

if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    for name in ('master', 'mask', 'candidate', 'output'):
        p.add_argument(name, type=Path)
    p.add_argument('--scene', choices=SCENES, required=True)
    p.add_argument('--season', choices=SEASONS, required=True)
    p.add_argument('--quality', choices=SIZES, required=True)
    a = p.parse_args()
    print(prepare(a.master, a.mask, a.candidate, a.output, a.scene, a.season, a.quality))
