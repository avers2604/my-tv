import hashlib
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import stage_photo19k as stage


class StagePhoto19kTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.pack = self.root / 'pack.zip'
        self.dest = self.root / 'staged'
        self.name = 'mytv-photo/photo-domestic-test/full/window.webp'
        self.data = b'fixture'
        self.checksum = hashlib.sha256(self.data).hexdigest().encode() + b'\n'

    def write(self, entries):
        with zipfile.ZipFile(self.pack, 'w') as archive:
            for name, data in entries:
                archive.writestr(name, data)

    def verify(self, entries):
        self.write(entries)
        with patch.object(stage, 'PACK_SHA256', hashlib.sha256(self.pack.read_bytes()).hexdigest()), \
                patch.object(stage, 'ASSET_COUNT', 1):
            return stage.stage(self.pack, self.dest)

    def test_exact_hash_is_required(self):
        self.write([(self.name, self.data), (self.name+'.sha256', self.checksum)])
        with self.assertRaises(ValueError):
            stage.stage(self.pack, self.dest)
        self.assertFalse(self.dest.exists())

    def test_stages_validated_pair_without_overwriting(self):
        entries = [(self.name, self.data), (self.name+'.sha256', self.checksum)]
        self.assertEqual(self.verify(entries), 1)
        self.assertEqual((self.dest/self.name).read_bytes(), self.data)
        with self.assertRaises(ValueError):
            self.verify(entries)
        self.assertEqual((self.dest/self.name).read_bytes(), self.data)

    def test_rejects_bad_sidecar_or_missing_pair(self):
        for entries in [[(self.name, self.data)],
                        [(self.name, self.data), (self.name+'.sha256', b'0'*64+b'\n')]]:
            with self.assertRaises(ValueError):
                self.verify(entries)
            self.assertFalse(self.dest.exists())

    def test_rejects_traversal_and_unexpected_category(self):
        for name in ['mytv-photo/photo-domestic-test/full/../../evil.webp',
                     'mytv-photo/unknown/full/window.webp',
                     '/mytv-photo/photo-domestic-test/full/window.webp']:
            with self.assertRaises(ValueError):
                self.verify([(name,self.data),(name+'.sha256',self.checksum)])
            self.assertFalse(self.dest.exists())

    def test_rejects_oversize_payload(self):
        data = b'x'*(1024*1024+1)
        with self.assertRaises(ValueError):
            self.verify([(self.name,data),(self.name+'.sha256',hashlib.sha256(data).hexdigest().encode()+b'\n')])
        self.assertFalse(self.dest.exists())


if __name__ == '__main__':
    unittest.main()
