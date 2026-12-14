import hashlib
import tempfile
import unittest
from pathlib import Path
from PIL import Image
from prepare_season_mask import prepare


class SeasonMaskTest(unittest.TestCase):
    def test_digest_binding_and_lossless_mask(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            master=root/'master.webp'
            mask=root/'mask.png'
            Image.new('RGB',(960,540),(80,120,60)).save(master,'WEBP',lossless=True)
            Image.new('RGBA',(960,540),(255,0,0,255)).save(mask)
            result=prepare(master,mask,root,'lake','lite')
            self.assertIn(hashlib.sha256(master.read_bytes()).hexdigest(),result.name)
            self.assertEqual(hashlib.sha256(result.read_bytes()).hexdigest(),
                             result.with_name(result.name+'.sha256').read_text().strip())
            with Image.open(result) as image:
                self.assertEqual((255,0,0,255),image.convert('RGBA').getpixel((100,100)))

    def test_rejects_wrong_dimensions_and_unknown_channel(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            master=root/'master.webp'
            mask=root/'mask.png'
            Image.new('RGB',(960,540)).save(master,'WEBP',lossless=True)
            Image.new('RGBA',(100,100),(255,0,0,255)).save(mask)
            with self.assertRaises(ValueError):
                prepare(master,mask,root,'lake','lite')
            Image.new('RGBA',(960,540),(0,0,255,255)).save(mask)
            with self.assertRaises(ValueError):
                prepare(master,mask,root,'lake','lite')


if __name__=='__main__':
    unittest.main()
