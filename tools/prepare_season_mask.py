#!/usr/bin/env python3
"""Bind a manually reviewed, aligned vegetation/snow mask to a My TV master."""
import argparse
import hashlib
from pathlib import Path
from io import BytesIO
from PIL import Image

SIZES = {'full': (1600, 900), 'lite': (960, 540)}
LIMIT = 1024 * 1024
SCENES = ('lake', 'city', 'coast', 'window')


def prepare(master, source_mask, output, scene, quality):
    size = SIZES[quality]
    if scene not in SCENES:
        raise ValueError('unsupported scene')
    data = master.read_bytes()
    if not 0 < len(data) <= LIMIT:
        raise ValueError('master exceeds byte limit')
    with Image.open(BytesIO(data)) as img:
        if img.format != 'WEBP' or img.size != size or getattr(img, 'n_frames', 1) != 1:
            raise ValueError('master must be a static WebP with exact dimensions')
    with Image.open(source_mask) as img:
        if img.size != size or getattr(img, 'n_frames', 1) != 1:
            raise ValueError('mask must be a static image aligned to the master, no resize')
        mask = img.convert('RGBA')
    r, g, b, a = mask.split()
    if b.getextrema()[1] != 0:
        raise ValueError('blue channel must be zero; red=vegetation, green=snow')
    buffer = BytesIO()
    mask.save(buffer, 'WEBP', lossless=True, exact=True, method=6)
    payload = buffer.getvalue()
    if len(payload) > LIMIT:
        raise ValueError('encoded mask exceeds byte limit')
    digest = hashlib.sha256(data).hexdigest()
    root = output / 'photo-season-test' / quality
    root.mkdir(parents=True, exist_ok=True)
    result = root / f'{scene}-{digest}-mask.webp'
    result.write_bytes(payload)
    result.with_name(result.name + '.sha256').write_text(hashlib.sha256(payload).hexdigest()+'\n', encoding='ascii')
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('master', type=Path)
    parser.add_argument('mask', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--scene', choices=SCENES, required=True)
    parser.add_argument('--quality', choices=SIZES, required=True)
    args = parser.parse_args()
    print(prepare(args.master, args.mask, args.output, args.scene, args.quality))


if __name__ == '__main__':
    main()
