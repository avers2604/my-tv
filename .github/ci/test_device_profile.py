import unittest
import sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'tools'))
from device_profile import collect, parse_size, parse_package, parse_mem

class DeviceProfileTest(unittest.TestCase):
    def test_sizes(self):
        self.assertEqual({'reported_physical':[1920,1080],'override':[1280,720]}, parse_size('Physical size: 1920x1080\nOverride size: 1280x720'))
        self.assertEqual({},parse_size('unknown'))
    def test_package(self):
        self.assertEqual({'version_code':123,'version_name':'1.2.3'},parse_package(' versionCode=123 minSdk=30 targetSdk=34\n versionName=1.2.3\n secret=xyz'))
        self.assertEqual({},parse_package('not found'))
    def test_memory(self):
        self.assertEqual(2097152,parse_mem('MemTotal: 2097152 kB\nMemFree: 3 kB'))
        self.assertIsNone(parse_mem('no data'))
    def test_collect_no_identifiers_or_actions(self):
        calls=[]
        def fake(*args):
            calls.append(args)
            if args==('getprop','ro.build.version.sdk'):return '30'
            if args==('getprop','ro.product.cpu.abilist'):return 'arm64-v8a,armeabi-v7a'
            if args==('getprop','ro.opengles.version'):return '196610'
            if args==('getprop','ro.config.low_ram'):return 'false'
            if args==('getprop','ro.product.model'):return 'Smart TV Pro'
            if args[0]=='dumpsys':return 'versionCode=7\nversionName=1.0\nprivate=secret'
            if args==('cat','/proc/meminfo'):return 'MemTotal: 12345 kB'
            return ''
        out=collect(fake,'io.github.avers2604.mytv')
        self.assertEqual(30,out['api']);self.assertTrue(out['api_eligible'])
        self.assertEqual([3,2],out['gles_advertised'])
        self.assertEqual(['arm64-v8a','armeabi-v7a'],out['abis'])
        self.assertFalse(out['low_ram_property'])
        self.assertNotIn('secret',str(out));self.assertNotIn('serial',out)
        self.assertEqual('NOT_RUN',out['acceptance'])
        self.assertTrue(all(c[0] in ('getprop','cat','wm','dumpsys') for c in calls))
    def test_missing_and_old_sdk(self):
        out=collect(lambda *a:'29' if a==('getprop','ro.build.version.sdk') else '', 'io.github.avers2604.mytv')
        self.assertFalse(out['api_eligible']);self.assertIsNone(out['low_ram_property'])
        self.assertIsNone(collect(lambda *a:'','io.github.avers2604.mytv')['api_eligible'])
        with self.assertRaises(ValueError):collect(lambda *a:'','bad;cmd')
