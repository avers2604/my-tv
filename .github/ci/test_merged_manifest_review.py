import unittest
import xml.etree.ElementTree as ET
from manifest_policy import A, ROOT
from merged_manifest_review import MODULES, inspect

class MergedManifestReviewTest(unittest.TestCase):
    def source(self,module):
        return ET.parse(ROOT/MODULES[module][0]).getroot()
    def test_existing_exports(self):
        for module in MODULES:
            with self.subTest(module=module):
                self.assertEqual("policy-passed",inspect(self.source(module),module)["status"])
    def test_library_permission_review(self):
        root=self.source("tv")
        ET.SubElement(root,"uses-permission",{A+"name":"android.permission.WAKE_LOCK"})
        report=inspect(root,"tv")
        self.assertEqual("review-required",report["status"])
        self.assertIn("android.permission.WAKE_LOCK",report["addedPermissions"])
    def test_new_dangerous_permission_blocks(self):
        root=self.source("tv")
        ET.SubElement(root,"uses-permission",{A+"name":"android.permission.RECORD_AUDIO"})
        self.assertEqual("blocked",inspect(root,"tv")["status"])
    def test_export_without_protection_blocks(self):
        root=self.source("tv")
        ET.SubElement(root.find("application"),"receiver",{A+"name":"library.Receiver",A+"exported":"true"})
        self.assertEqual("blocked",inspect(root,"tv")["status"])
    def test_protected_library_export_review(self):
        root=self.source("tv")
        ET.SubElement(root.find("application"),"receiver",{A+"name":"library.Receiver",A+"exported":"true",A+"permission":"android.permission.DUMP"})
        self.assertEqual("review-required",inspect(root,"tv")["status"])
