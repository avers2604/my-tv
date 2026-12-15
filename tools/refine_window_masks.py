#!/usr/bin/env python3
"""Refine only the registered PHOTO-09c window masks; preserve all encoded masters.
Offline authoring tool (Pillow + NumPy). Output is a staged runtime asset ZIP.
"""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import zipfile

import numpy as np
from PIL import Image, ImageFilter

PACK_SHA = '97c1a72ff7e87fbd2dd71627c24a10c836393c935cbf3d94d584e08881d73181'
WINDOW = {
    'full': '7e00a17873ae9762bf5374e01906e1f4b45d9f57c8e3fc45e5fe6788d4a5de9f',
    'lite': 'ad958f7ec0f45373f586940ae19e0a65e5198d747d3582480cf01763aba92402',
}
SIZES = {'full': (1600, 900), 'lite': (960, 540)}
NATURE = {'full': (320, 180), 'lite': (160, 90)}


def digest(data):
    return hashlib.sha256(data).hexdigest()


def decode(data, size):
    with Image.open(BytesIO(data)) as im:
        if im.format != 'WEBP' or im.size != size or getattr(im, 'n_frames', 1) != 1:
            raise ValueError('unexpected image format or dimensions')
        return im.convert('RGB')


def encode(im, cap):
    stream = BytesIO()
    im.save(stream, 'WEBP', lossless=True, exact=True, method=6)
    data = stream.getvalue()
    if not 0 < len(data) <= cap:
        raise ValueError('mask exceeds runtime budget')
    return data


def smooth(lo, hi, value):
    t = np.clip((value-lo)/(hi-lo), 0, 1)
    return t*t*(3-2*t)


def masks(master, old_season, old_nature):
    rgb = np.asarray(master, dtype=np.float32)
    h, w = rgb.shape[:2]
    if master.size != SIZES['full'] or old_season.size != master.size or old_nature.size != NATURE['full']:
        raise ValueError('expected registered full-size window inputs')
    r, g, b = rgb.transpose(2, 0, 1)
    yy, xx = np.ogrid[:h, :w]
    y = (yy+.5)/h
    x = (xx+.5)/w
    edge = np.minimum(np.minimum(x, 1-x), np.minimum(y, 1-y))
    # Bring weights smoothly to zero *inside* the existing Java protected edge.
    feather = smooth(.018, .035, edge)
    season = np.asarray(old_season, dtype=np.float32).copy()
    season[:, :, :2] *= feather[:, :, None]
    season[:, :, 2] = 0
    season = Image.fromarray(np.rint(season).astype(np.uint8), 'RGB')

    # This color selection is calibrated only to the exact overcast garden master.
    # Restrict to upper sky, reject green/yellow foliage and erode bright boundaries.
    sky = (smooth(125, 185, np.minimum(np.minimum(r, g), b)) *
           smooth(-9, 3, b-g) * smooth(-14, 0, b-r) *
           (1-smooth(.34, .43, y)))
    sky = Image.fromarray(np.rint(255*sky).astype(np.uint8), 'L')
    sky = sky.filter(ImageFilter.MinFilter(7)).filter(ImageFilter.GaussianBlur(2))
    # Retain conservative hand-selected leaf-origin regions, but only on foliage.
    prior_leaf = np.asarray(old_nature.getchannel('G').resize(master.size, Image.Resampling.NEAREST), dtype=np.float32)/255
    foliage = smooth(5, 23, g-b)*smooth(-15, 5, g-r)
    leaves = np.rint(255*prior_leaf*foliage).astype(np.uint8)
    nature = Image.merge('RGB', (sky, Image.fromarray(leaves, 'L'), Image.new('L', master.size)))
    return season, nature


def source_entries(path):
    with path.open('rb') as stream:
        raw = stream.read(4*1024*1024+1)
    if digest(raw) != PACK_SHA:
        raise ValueError('source is not the registered PHOTO-09c archive')
    entries = {}
    with zipfile.ZipFile(BytesIO(raw)) as z:
        for profile, sha in WINDOW.items():
            names = [f'photo-domestic-test/{profile}/{name}.webp' for name in
                     ('fireplace', 'aquarium', 'window', 'fish-1', 'fish-2', 'fish-3', 'plant')]
            names += [f'photo-season-test/{profile}/window-{sha}-mask.webp',
                      f'photo-nature-test/{profile}/window-{sha}-nature.webp']
            for name in names:
                data = z.read(name)
                if digest(data) != z.read(name+'.sha256').decode('ascii').strip():
                    raise ValueError('source asset digest mismatch')
                entries[name] = data
    return entries


def refine(source, output):
    entries = source_entries(source)
    sha = WINDOW['full']
    master = decode(entries['photo-domestic-test/full/window.webp'], SIZES['full'])
    season, nature = masks(master,
        decode(entries[f'photo-season-test/full/window-{sha}-mask.webp'], SIZES['full']),
        decode(entries[f'photo-nature-test/full/window-{sha}-nature.webp'], NATURE['full']))
    for profile, sha in WINDOW.items():
        # Both masks use the same normalized source composition, not independent variants.
        entries[f'photo-season-test/{profile}/window-{sha}-mask.webp'] = encode(
            season.resize(SIZES[profile], Image.Resampling.BOX), 1024*1024)
        entries[f'photo-nature-test/{profile}/window-{sha}-nature.webp'] = encode(
            nature.resize(NATURE[profile], Image.Resampling.BOX), 256*1024)
    with zipfile.ZipFile(output, 'x', compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for name, data in sorted(entries.items()):
            for filename, payload in ((name, data), (name+'.sha256', (digest(data)+'\n').encode('ascii'))):
                info = zipfile.ZipInfo('mytv-photo/'+filename, (2026, 12, 15, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(info, payload)
    return len(entries)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    print(f'Prepared {refine(args.source, args.output)} runtime textures with sidecars')
