#!/usr/bin/env python3
"""Combine the exact PHOTO-13b kit and optional PHOTO-14d winter layers.
The original archives remain unchanged. No direct ZIP extraction or Android dependencies.
"""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import os
import tempfile
import zipfile

import numpy as np
from PIL import Image
from prepare_season_layer import permitted
from stage_registered_photo_pack import LAKE, stage as stage_base

WINTER_SHA = 'f41bf8537902405cdb0d14ebf89bdf45f0489a26dc5bddfce8d81e8d38daae29'
LIMIT = 1024 * 1024
SIZES = {'full': (1600, 900), 'lite': (960, 540)}


def winter_names():
    return {f'mytv-photo/photo-season-layer/{q}/lake-{digest}-winter.webp': q
            for q, digest in LAKE.items()}


def check_winter(pack, base_root):
    with pack.open('rb') as stream:
        raw = stream.read(3*LIMIT+1)
    if len(raw) > 3*LIMIT or hashlib.sha256(raw).hexdigest() != WINTER_SHA:
        raise ValueError('unexpected PHOTO-14d winter archive hash or size')
    layers = winter_names()
    names = set(layers) | {name+'.sha256' for name in layers}
    entries = {}
    with zipfile.ZipFile(BytesIO(raw)) as z:
        if set(z.namelist()) != names or len(z.namelist()) != len(names):
            raise ValueError('unexpected, missing or duplicate winter entry')
        for name, q in layers.items():
            sidecar = name+'.sha256'
            if not 0 < z.getinfo(name).file_size <= LIMIT or not 0 < z.getinfo(sidecar).file_size <= 66:
                raise ValueError('winter asset exceeds budget')
            data, checksum = z.read(name), z.read(sidecar)
            if hashlib.sha256(data).hexdigest() != checksum.decode('ascii').strip():
                raise ValueError('winter layer checksum mismatch')
            mask_path = base_root/f'mytv-photo/photo-season-test/{q}/lake-{LAKE[q]}-mask.webp'
            with Image.open(BytesIO(data)) as img, Image.open(mask_path) as mask:
                if (img.format != 'WEBP' or img.size != SIZES[q] or mask.size != img.size
                        or getattr(img, 'n_frames', 1) != 1 or 'A' not in img.getbands()):
                    raise ValueError('invalid static RGBA winter layer')
                alpha = np.asarray(img.getchannel('A'))
                if not np.any(alpha) or np.any(alpha > permitted(mask.convert('RGBA'), 'lake', 'winter')):
                    raise ValueError('winter layer outside permission mask or empty')
            entries[name], entries[sidecar] = data, checksum
    return entries


def stage(base, winter, destination):
    if destination.exists() or destination.is_symlink():
        raise ValueError('destination already exists; choose a fresh directory')
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='.mytv-photo-bundle-', dir=destination.parent) as tmp:
        work = Path(tmp)/'staged'
        count = stage_base(base, work)
        entries = check_winter(winter, work)
        for name, data in entries.items():
            target = work/name
            target.parent.mkdir(parents=True, exist_ok=True)
            with target.open('xb') as f:
                f.write(data)
        if destination.exists() or destination.is_symlink():
            raise ValueError('destination already exists')
        work.rename(destination)
    return count+len(entries)//2


def build_zip(base, winter, output):
    if output.exists() or output.is_symlink():
        raise ValueError('output already exists')
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='.mytv-photo-bundle-', dir=output.parent) as tmp:
        root = Path(tmp)/'staged'
        count = stage(base, winter, root)
        archive = Path(tmp)/'bundle.zip'
        with zipfile.ZipFile(archive, 'x', compression=zipfile.ZIP_DEFLATED) as z:
            for path in sorted(p for p in root.rglob('*') if p.is_file()):
                info = zipfile.ZipInfo(path.relative_to(root).as_posix(), (2026,12,15,0,0,0))
                info.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(info, path.read_bytes())
        # Publish only a fully written ZIP, without replacing an existing file.
        os.link(archive, output)
    return count


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('base', type=Path)
    parser.add_argument('winter', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--zip', action='store_true', help='write combined ZIP instead of staged directory')
    args = parser.parse_args()
    run = build_zip if args.zip else stage
    print(f'Prepared {run(args.base, args.winter, args.output)} verified WebPs with sidecars')
