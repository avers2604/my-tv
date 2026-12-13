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

    def test_androidx_additions_reviewed_only_with_exact_protection(self):
        root=self.source("tv")
        root.set("package","io.github.avers2604.mytv")
        name="io.github.avers2604.mytv.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        decl=ET.SubElement(root,"permission",{A+"name":name,A+"protectionLevel":"signature"})
        ET.SubElement(root,"uses-permission",{A+"name":name})
        receiver=ET.SubElement(root.find("application"),"receiver",{
            A+"name":"androidx.profileinstaller.ProfileInstallReceiver",
            A+"exported":"true",A+"permission":"android.permission.DUMP"})
        report=inspect(root,"tv")
        self.assertEqual("policy-passed",report["status"])
        self.assertEqual([name],report["reviewedPermissions"])
        self.assertEqual(["androidx.profileinstaller.ProfileInstallReceiver"],report["reviewedExportedComponents"])
        decl.set(A+"protectionLevel","normal")
        self.assertEqual("blocked",inspect(root,"tv")["status"])
        decl.set(A+"protectionLevel","signature")
        receiver.set(A+"permission","android.permission.WRITE_SECURE_SETTINGS")
        self.assertEqual("blocked",inspect(root,"tv")["status"])
    def test_missing_signature_declaration_and_wrong_package(self):
        root=self.source("tv")
        root.set("package","io.github.avers2604.mytv")
        name="io.github.avers2604.mytv.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        permission=ET.SubElement(root,"uses-permission",{A+"name":name})
        self.assertEqual("blocked",inspect(root,"tv")["status"])
        permission.set(A+"name","other.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        self.assertEqual("blocked",inspect(root,"tv")["status"])
