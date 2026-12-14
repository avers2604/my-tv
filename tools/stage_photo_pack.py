#!/usr/bin/env python3
"""Stage only verified PHOTO-09c runtime assets; never extract previews or arbitrary paths."""
import argparse
import hashlib
from pathlib import Path
import shutil
import tempfile
import zipfile

PACK_SHA256 = '97c1a72ff7e87fbd2dd71627c24a10c836393c935cbf3d94d584e08881d73181'
PACK_MAX = 4 * 1024 * 1024
WINDOW = {
    'full': '7e00a17873ae9762bf5374e01906e1f4b45d9f57c8e3fc45e5fe6788d4a5de9f',
    'lite': 'ad958f7ec0f45373f586940ae19e0a65e5198d747d3582480cf01763aba92402',
}


def expected_assets():
    result = {}
    for quality, digest in WINDOW.items():
        for name in ('fireplace', 'aquarium', 'window', 'fish-1', 'fish-2', 'fish-3', 'plant'):
            result[f'photo-domestic-test/{quality}/{name}.webp'] = 256 * 1024 if name.startswith('fish-') or name == 'plant' else 1024 * 1024
        result[f'photo-season-test/{quality}/window-{digest}-mask.webp'] = 1024 * 1024
        result[f'photo-nature-test/{quality}/window-{digest}-nature.webp'] = 256 * 1024
    return result


def stage(pack: Path, destination: Path):
    if destination.exists() or destination.is_symlink():
        raise ValueError('destination already exists; choose a fresh directory')
    # Use the verified bytes, not a second open of a potentially replaced archive.
    with pack.open('rb') as stream:
        raw = stream.read(PACK_MAX + 1)
    if len(raw) > PACK_MAX or hashlib.sha256(raw).hexdigest() != PACK_SHA256:
        raise ValueError('unexpected PHOTO-09c archive hash or size')
    import io
    entries = {}
    with zipfile.ZipFile(io.BytesIO(raw)) as archive:
        if len(set(archive.namelist())) != len(archive.namelist()):
            raise ValueError('duplicate ZIP entry')
        for name, limit in expected_assets().items():
            sidecar = name + '.sha256'
            if not 0 < archive.getinfo(name).file_size <= limit or not 0 < archive.getinfo(sidecar).file_size <= 66:
                raise ValueError(f'asset exceeds budget: {name}')
            data, checksum = archive.read(name), archive.read(sidecar)
            if hashlib.sha256(data).hexdigest() != checksum.decode('ascii').strip():
                raise ValueError(f'asset checksum mismatch: {name}')
            if data[:4] != b'RIFF' or data[8:12] != b'WEBP':
                raise ValueError(f'expected WebP: {name}')
            entries[name], entries[sidecar] = data, checksum
    destination.parent.mkdir(parents=True, exist_ok=True)
    work = Path(tempfile.mkdtemp(prefix='.mytv-photo-', dir=destination.parent))
    try:
        for name, data in entries.items():
            target = work / 'mytv-photo' / name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
        work.rename(destination)
    finally:
        if work.exists():
            shutil.rmtree(work)
    return len(entries) // 2


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('pack', type=Path)
    parser.add_argument('destination', type=Path)
    args = parser.parse_args()
    print(f'Staged {stage(args.pack, args.destination)} verified WebP assets')
