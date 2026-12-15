import hashlib
import os
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
import zipfile

import stage_photo_bundle as bundle

BASE = Path(os.environ.get('MYTV_PHOTO13B_PACK', 'My-TV-PHOTO-13b-staged-assets.zip'))
WINTER = Path(os.environ.get('MYTV_PHOTO14D_PACK', 'My-TV-PHOTO-14d-winter-test.zip'))

@unittest.skipUnless(BASE.is_file() and WINTER.is_file(), 'set both pack environment variables')
class BundleTest(unittest.TestCase):
    def test_exact_merge_and_deterministic_zip(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp); dst = root/'staged'; a = root/'a.zip'; b = root/'b.zip'
            self.assertEqual(26, bundle.stage(BASE, WINTER, dst))
            with zipfile.ZipFile(BASE) as old, zipfile.ZipFile(WINTER) as extra:
                expected = {name: archive.read(name) for archive in (old, extra) for name in archive.namelist()}
            self.assertEqual(expected, {p.relative_to(dst).as_posix():p.read_bytes() for p in dst.rglob('*') if p.is_file()})
            bundle.build_zip(BASE, WINTER, a); bundle.build_zip(BASE, WINTER, b)
            self.assertEqual(a.read_bytes(), b.read_bytes())
            with zipfile.ZipFile(a) as z:
                self.assertIsNone(z.testzip())
                self.assertEqual(expected, {n:z.read(n) for n in z.namelist()})
            with self.assertRaises((ValueError, FileExistsError)):
                bundle.build_zip(BASE, WINTER, a)
            with self.assertRaises(ValueError):
                bundle.stage(BASE, WINTER, dst)
    def test_wrong_archive_and_missing_layer_rejected(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp); bad = root/'bad.zip'; dst = root/'staged'
            raw = WINTER.read_bytes(); bad.write_bytes(raw[:-1]+bytes([raw[-1]^1]))
            with self.assertRaises(ValueError): bundle.stage(BASE, bad, dst)
            self.assertFalse(dst.exists())
            with zipfile.ZipFile(WINTER) as z, zipfile.ZipFile(bad,'w',compression=zipfile.ZIP_DEFLATED) as out:
                for name in z.namelist()[1:]:out.writestr(name,z.read(name))
            with patch.object(bundle, 'WINTER_SHA', hashlib.sha256(bad.read_bytes()).hexdigest()):
                with self.assertRaises(ValueError): bundle.stage(BASE,bad,dst)
            self.assertFalse(dst.exists())
    def test_overpaint_and_rehashed_sidecar_rejected(self):
        from PIL import Image
        from io import BytesIO
        with TemporaryDirectory() as tmp:
            root=Path(tmp); bad=root/'bad.zip'; dst=root/'staged'
            victim=next(n for n in bundle.winter_names() if '/full/' in n)
            buf=BytesIO(); Image.new('RGBA',(1600,900),(255,255,255,254)).save(buf,'WEBP',lossless=True)
            data=buf.getvalue()
            with zipfile.ZipFile(WINTER) as z, zipfile.ZipFile(bad,'w',compression=zipfile.ZIP_DEFLATED) as out:
                for n in z.namelist():
                    value=data if n==victim else (hashlib.sha256(data).hexdigest()+'\n').encode('ascii') if n==victim+'.sha256' else z.read(n)
                    out.writestr(n,value)
            with patch.object(bundle,'WINTER_SHA',hashlib.sha256(bad.read_bytes()).hexdigest()):
                with self.assertRaisesRegex(ValueError,'permission'): bundle.stage(BASE,bad,dst)
            self.assertFalse(dst.exists())
if __name__=='__main__':unittest.main()
