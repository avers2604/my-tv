import unittest
from pathlib import Path
import tempfile
import apk_preflight as p

PACKAGE = 'io.github.avers2604.mytv'
CERT = 'a'*64


def badging(code=25, package=PACKAGE, extra='', minimum=30, target=34):
    return (f"package: name='{package}' versionCode='{code}' versionName='4.4' {extra}\n"
            f"sdkVersion:'{minimum}'\ntargetSdkVersion:'{target}'\n")


def signature(cert=CERT, count=1):
    return f'Verifies\nNumber of signers: {count}\nSigner #1 certificate SHA-256 digest: {cert}\n'


class PreflightTest(unittest.TestCase):
    def test_strict_metadata(self):
        self.assertEqual(p.parse_badging(badging()), (PACKAGE,25,30,34))
        for raw in (badging(extra="split='config.arm64_v8a'"), badging(extra="versionCodeMajor='1'"),
                    badging(code=0), badging()+badging(), badging().replace("sdkVersion:'30'",'')):
            with self.assertRaises(ValueError):
                p.parse_badging(raw)

    def test_min_sdk_label_from_newer_aapt2(self):
        legacy = badging()
        current = legacy.replace("sdkVersion:'30'", "minSdkVersion:'30'")
        self.assertEqual(p.parse_badging(current), (PACKAGE, 25, 30, 34))
        with self.assertRaises(ValueError):
            p.parse_badging(current + "sdkVersion:'31'\n")

    def test_strict_signer(self):
        self.assertEqual(p.parse_signer(signature(CERT.upper())), CERT)
        for raw in (signature(count=2), signature('bad'), signature()+signature(),
                    signature().replace('Verifies','DOES NOT VERIFY')):
            with self.assertRaises(ValueError):
                p.parse_signer(raw)

    def test_compatibility_is_not_acceptance(self):
        old = p.Identity(PACKAGE,25,30,34,CERT,'1'*64)
        new = p.Identity(PACKAGE,26,30,34,CERT,'2'*64)
        self.assertEqual(p.compare(old,new,PACKAGE,30), [])
        for other, reason in ((p.Identity(PACKAGE,25,30,34,CERT,'2'*64),'version_not_newer'),
                              (p.Identity(PACKAGE,26,30,34,'b'*64,'2'*64),'signer_mismatch'),
                              (p.Identity('other.app',26,30,34,CERT,'2'*64),'package_mismatch'),
                              (p.Identity(PACKAGE,26,31,34,CERT,'2'*64),'candidate_sdk_policy'),
                              (p.Identity(PACKAGE,26,30,35,CERT,'2'*64),'candidate_sdk_policy')):
            self.assertIn(reason,p.compare(old,other,PACKAGE,30))
        self.assertIn('device_api_unsupported',p.compare(old,new,PACKAGE,29))

    def test_inspect_uses_device_api_and_detects_changed_file(self):
        with tempfile.TemporaryDirectory() as d:
            apk=Path(d)/'app.apk';apk.write_bytes(b'fixture')
            commands=[]
            def run(args):
                commands.append(args)
                return badging() if args[0]=='aapt2' else signature()
            self.assertEqual(p.inspect(apk,32,'aapt2','apksigner',run).signer_sha256,CERT)
            self.assertEqual(commands[1][1:-1],['verify','--verbose','--print-certs','--min-sdk-version','32','--max-sdk-version','32'])
            def changed(args):
                if args[0]=='aapt2':return badging()
                apk.write_bytes(b'changed');return signature()
            with self.assertRaises(ValueError):p.inspect(apk,32,'aapt2','apksigner',changed)

    def test_report_never_grants_acceptance(self):
        old=p.Identity(PACKAGE,25,30,34,CERT,'1'*64)
        new=p.Identity(PACKAGE,26,30,34,CERT,'2'*64)
        self.assertEqual(p.report(old,new,PACKAGE,30)['identity_check'],'MATCH')
        self.assertEqual(p.report(old,new,PACKAGE,30)['acceptance'],'NOT_RUN')
        self.assertEqual(p.report(old,old,PACKAGE,30)['identity_check'],'BLOCKED')

if __name__=='__main__':unittest.main()
