#!/usr/bin/env python3
"""Verify and stage the exact PHOTO-13b asset pack into a fresh Gradle asset root."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import shutil
import tempfile
import zipfile
from PIL import Image

PACK_SHA256 = '512499fb6da06e6b1fb2031daccbd25f28d711c054e33e8ffbcf23ff52e54e02'
PACK_MAX = 4 * 1024 * 1024
WINDOW = {'full': '7e00a17873ae9762bf5374e01906e1f4b45d9f57c8e3fc45e5fe6788d4a5de9f',
          'lite': 'ad958f7ec0f45373f586940ae19e0a65e5198d747d3582480cf01763aba92402'}
LAKE = {'full': 'f03c804ccb6f3f4da423825e3ac9d8ca270e8cb9a11c0fbced6819a9f06f472a',
        'lite': 'bb5fe3d8d7ceddd063cfb19e2ca9c36624569d17da5be76070c184d06dcd5f24'}


def expected_assets():
    assets = {}
    for quality in ('full', 'lite'):
        full = quality == 'full'
        size = (1600, 900) if full else (960, 540)
        nature = (320, 180) if full else (160, 90)
        root = f'mytv-photo/photo-domestic-test/{quality}/'
        for name in ('fireplace', 'aquarium', 'window'):
            assets[root+name+'.webp'] = (size, 1024*1024, False, WINDOW[quality] if name == 'window' else None)
        for name in ('fish-1', 'fish-2', 'fish-3', 'plant'):
            dims = (256, 128) if full else (128, 64)
            if name == 'plant':
                dims = dims[::-1]
            assets[root+name+'.webp'] = (dims, 256*1024, True, None)
        assets[f'mytv-photo/photo-registered-v2/{quality}/lake.webp'] = (size, 1024*1024, False, LAKE[quality])
        for name, hashes in (('window', WINDOW), ('lake', LAKE)):
            prefix = f'{quality}/{name}-{hashes[quality]}'
            assets[f'mytv-photo/photo-season-test/{prefix}-mask.webp'] = (size, 1024*1024, False, None)
            assets[f'mytv-photo/photo-nature-test/{prefix}-nature.webp'] = (nature, 256*1024, False, None)
    return assets


def stage(pack: Path, destination: Path):
    if destination.exists() or destination.is_symlink():
        raise ValueError('destination already exists; choose a fresh directory')
    with pack.open('rb') as stream:
        raw = stream.read(PACK_MAX+1)
    if len(raw) > PACK_MAX or hashlib.sha256(raw).hexdigest() != PACK_SHA256:
        raise ValueError('unexpected PHOTO-13b archive hash or size')
    assets = expected_assets()
    names = set(assets) | {name+'.sha256' for name in assets}
    entries = {}
    with zipfile.ZipFile(BytesIO(raw)) as z:
        if set(z.namelist()) != names or len(z.namelist()) != len(names):
            raise ValueError('unexpected, missing or duplicate ZIP entry')
        for name, (size, cap, sprite, pinned) in assets.items():
            sidecar = name+'.sha256'
            if not 0 < z.getinfo(name).file_size <= cap or not 0 < z.getinfo(sidecar).file_size <= 66:
                raise ValueError(f'asset exceeds budget: {name}')
            data, checksum = z.read(name), z.read(sidecar)
            digest = hashlib.sha256(data).hexdigest()
            if digest != checksum.decode('ascii').strip() or (pinned and digest != pinned):
                raise ValueError(f'asset digest mismatch: {name}')
            with Image.open(BytesIO(data)) as image:
                if image.format != 'WEBP' or image.size != size or getattr(image, 'n_frames', 1) != 1:
                    raise ValueError(f'invalid static WebP: {name}')
                image.load()
                if sprite:
                    alpha = image.convert('RGBA').getchannel('A')
                    w, h = size
                    if max(alpha.getpixel(p) for p in ((0,0),(w-1,0),(0,h-1),(w-1,h-1))) > 16:
                        raise ValueError(f'opaque sprite corners: {name}')
            entries[name], entries[sidecar] = data, checksum
    destination.parent.mkdir(parents=True, exist_ok=True)
    work = Path(tempfile.mkdtemp(prefix='.mytv-photo13b-', dir=destination.parent))
    try:
        for name, data in entries.items():
            target = work/name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
        if destination.exists() or destination.is_symlink():
            raise ValueError('destination already exists')
        work.rename(destination)
    finally:
        if work.exists():
            shutil.rmtree(work)
    return len(assets)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('pack', type=Path)
    parser.add_argument('destination', type=Path)
    args = parser.parse_args()
    print(f'Staged {stage(args.pack, args.destination)} verified WebP assets')
