import unittest
import xml.etree.ElementTree as ET
from manifest_policy import ROOT,A,POLICY,validate

class ManifestPolicyTest(unittest.TestCase):
    def test_current_manifests(self):
        for path,policy in POLICY.items():
            with self.subTest(path=path):
                self.assertTrue(validate(ET.parse(ROOT/path).getroot(),policy))
    def test_reject_permission_and_export_drift(self):
        path=next(iter(POLICY))
        root=ET.parse(ROOT/path).getroot()
        ET.SubElement(root,"uses-permission",{A+"name":"android.permission.RECORD_AUDIO"})
        with self.assertRaises(ValueError):validate(root,POLICY[path])
        root=ET.parse(ROOT/path).getroot()
        ET.SubElement(root.find("application"),"activity",{A+"name":".Unexpected",A+"exported":"true"})
        with self.assertRaises(ValueError):validate(root,POLICY[path])
    def test_protected_component_must_keep_permission(self):
        path=next(iter(POLICY))
        root=ET.parse(ROOT/path).getroot()
        for e in root.find("application"):
            if e.get(A+"name")==".ThemeProvider":del e.attrib[A+"permission"]
        with self.assertRaises(ValueError):validate(root,POLICY[path])
