import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
import zipfile
import hashlib
import os

import stage_registered_photo_pack as stage

PACK = Path(os.environ.get('MYTV_PHOTO13B_PACK', 'My-TV-PHOTO-13b-staged-assets.zip'))

@unittest.skipUnless(PACK.is_file(), 'set MYTV_PHOTO13B_PACK to the original archive')
class StageTest(unittest.TestCase):
    def test_valid_archive_and_existing_destination(self):
        with TemporaryDirectory() as tmp:
            dst = Path(tmp)/'staged'
            self.assertEqual(24, stage.stage(PACK, dst))
            self.assertEqual(48, len([p for p in dst.rglob('*') if p.is_file()]))
            with self.assertRaises(ValueError):
                stage.stage(PACK, dst)

    def test_corruption_and_traversal_rejected_without_writes(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp); bad = root/'bad.zip'; dst = root/'staged'
            raw = PACK.read_bytes()
            bad.write_bytes(raw[:-1]+bytes([raw[-1]^1]))
            with self.assertRaises(ValueError):
                stage.stage(bad, dst)
            self.assertFalse(dst.exists())
            with zipfile.ZipFile(PACK) as src, zipfile.ZipFile(bad,'w') as out:
                for name in src.namelist():
                    out.writestr(name,src.read(name))
                out.writestr('../escaped.webp',b'bad')
            with patch.object(stage,'PACK_SHA256',hashlib.sha256(bad.read_bytes()).hexdigest()):
                with self.assertRaises(ValueError):
                    stage.stage(bad,dst)
            self.assertFalse(dst.exists())
            self.assertFalse((root/'escaped.webp').exists())

    def test_missing_and_modified_asset(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp); bad = root/'bad.zip'; dst = root/'staged'
            victim='mytv-photo/photo-registered-v2/full/lake.webp'
            for missing in (True,False):
                with zipfile.ZipFile(PACK) as src, zipfile.ZipFile(bad,'w',compression=zipfile.ZIP_DEFLATED) as out:
                    for name in src.namelist():
                        if missing and name==victim: continue
                        data=src.read(name)
                        if name==victim and not missing: data=data[:-1]+bytes([data[-1]^1])
                        out.writestr(name,data)
                with patch.object(stage,'PACK_SHA256',hashlib.sha256(bad.read_bytes()).hexdigest()):
                    with self.assertRaises(ValueError):stage.stage(bad,dst)
                self.assertFalse(dst.exists())

if __name__=='__main__':unittest.main()
