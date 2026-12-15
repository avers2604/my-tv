#!/usr/bin/env python3
"""Experimental texture-preserving winter layer for the exact registered lake.
Not a reconstruction of bare branches or frozen water. Offline only.
"""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import tempfile
import zipfile
import numpy as np
from PIL import Image, ImageFilter
from prepare_season_layer import prepare

PACK_SHA = '512499fb6da06e6b1fb2031daccbd25f28d711c054e33e8ffbcf23ff52e54e02'
LAKE = {'full': 'f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a',
        'lite': 'bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24'}
SIZES = {'full': (1600, 900), 'lite': (960, 540)}


def candidate(base, mask):
    rgb = np.asarray(base.convert('RGB'), dtype=np.float32)
    r, g, b = rgb.transpose(2, 0, 1)
    luminance = (54*r + 183*g + 19*b)/256
    low = np.asarray(Image.fromarray(luminance.astype(np.uint8)).filter(ImageFilter.GaussianBlur(2.5)), dtype=np.float32)
    detail = luminance-low
    # Preserve the source surface texture. Light-facing texture receives more snow.
    snow = np.asarray(mask.convert('RGBA'), dtype=np.float32)[:,:,1]/255
    frost = np.clip(78 + .78*luminance + 1.15*detail, 0, 255)
    ground = np.clip(151 + .36*low + 1.20*detail, 0, 255)
    weight = np.clip(snow*1.35, 0, 1)
    light = frost*(1-weight)+ground*weight
    color = np.stack((light-5, light+2, light+12), axis=-1)
    # Quantize just the authored layer for a bounded lossless WebP, not the master.
    color = np.clip(np.round(color/4)*4, 0, 255).astype(np.uint8)
    alpha = np.full(luminance.shape, 255, dtype=np.uint8)
    return Image.fromarray(np.dstack((color, alpha)), 'RGBA')


def build(pack, output):
    with pack.open('rb') as f:
        raw = f.read(4*1024*1024+1)
    if hashlib.sha256(raw).hexdigest() != PACK_SHA:
        raise ValueError('unregistered PHOTO-13b archive')
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        with zipfile.ZipFile(BytesIO(raw)) as z:
            for q, digest in LAKE.items():
                master = f'mytv-photo/photo-registered-v2/{q}/lake.webp'
                mask = f'mytv-photo/photo-season-test/{q}/lake-{digest}-mask.webp'
                for name in (master, mask, mask+'.sha256'):
                    dest = root/name
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    dest.write_bytes(z.read(name))
        full = LAKE['full']
        with Image.open(root/'mytv-photo/photo-registered-v2/full/lake.webp') as base, Image.open(root/f'mytv-photo/photo-season-test/full/lake-{full}-mask.webp') as mask:
            artwork = candidate(base, mask)
        entries = []
        for q, digest in LAKE.items():
            png = root/(q+'.png')
            artwork.resize(SIZES[q], Image.Resampling.BOX).save(png)
            path = prepare(root/f'mytv-photo/photo-registered-v2/{q}/lake.webp',
                           root/f'mytv-photo/photo-season-test/{q}/lake-{digest}-mask.webp',
                           png, root/'mytv-photo', 'lake', 'winter', q)
            entries.extend((path, path.with_name(path.name+'.sha256')))
        with zipfile.ZipFile(output, 'x', compression=zipfile.ZIP_DEFLATED) as z:
            for path in sorted(entries):
                info = zipfile.ZipInfo(path.relative_to(root).as_posix(), (2026,12,15,0,0,0))
                info.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(info, path.read_bytes())
    return len(entries)//2


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('pack', type=Path)
    p.add_argument('output', type=Path)
    a = p.parse_args()
    print('Winter layers:', build(a.pack, a.output))
