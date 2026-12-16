#!/usr/bin/env python3
"""Stage only the exact PHOTO-19k test archive; no APK build or device access."""
import argparse
import hashlib
from io import BytesIO
from pathlib import Path
import re
import tempfile
import zipfile

PACK_SHA256 = 'd8c4846a7a164ad459336432bdcf6793f460b03bb46767480ac611e079bddf84'
PACK_MAX = 24 * 1024 * 1024
ASSET_COUNT = 92
ASSET = re.compile(r'mytv-photo/(photo-domestic-test|photo-registered-v2|photo-nature-test|photo-season-test|photo-season-layer)/(full|lite)/([a-z0-9-]+)\.webp\Z')


def stage(pack: Path, destination: Path):
    if destination.exists() or destination.is_symlink():
        raise ValueError('destination already exists; choose a fresh directory')
    with pack.open('rb') as stream:
        raw = stream.read(PACK_MAX + 1)
    if len(raw) > PACK_MAX or hashlib.sha256(raw).hexdigest() != PACK_SHA256:
        raise ValueError('unexpected PHOTO-19k archive hash or size')
    entries = {}
    with zipfile.ZipFile(BytesIO(raw)) as archive:
        names = archive.namelist()
        assets = [name for name in names if ASSET.fullmatch(name)]
        expected = set(assets) | {name+'.sha256' for name in assets}
        if len(assets) != ASSET_COUNT or len(names) != 2*ASSET_COUNT or set(names) != expected:
            raise ValueError('unexpected, missing or duplicate ZIP entry')
        for name in assets:
            category, _, stem = ASSET.fullmatch(name).groups()
            limit = 256*1024 if category == 'photo-nature-test' or stem.startswith(('fish-', 'plant')) else 1024*1024
            sidecar = name+'.sha256'
            if not 0 < archive.getinfo(name).file_size <= limit or not 0 < archive.getinfo(sidecar).file_size <= 66:
                raise ValueError(f'asset exceeds budget: {name}')
            data, checksum = archive.read(name), archive.read(sidecar)
            if checksum.strip() != hashlib.sha256(data).hexdigest().encode('ascii'):
                raise ValueError(f'asset digest mismatch: {name}')
            entries[name], entries[sidecar] = data, checksum
    # Validate everything before creating the destination. Do not extract arbitrary ZIP paths.
    # Use a private parent directory and do not stage concurrently to the same destination.
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='.mytv-photo19k-', dir=destination.parent) as tmp:
        work = Path(tmp)/'staged'
        for name, data in entries.items():
            target = work/name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
        if destination.exists() or destination.is_symlink():
            raise ValueError('destination already exists')
        work.rename(destination)
    return len(assets)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('pack', type=Path)
    parser.add_argument('destination', type=Path)
    args = parser.parse_args()
    print(f'Staged {stage(args.pack, args.destination)} verified PHOTO-19k assets')
