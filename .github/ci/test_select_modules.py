import unittest
from select_modules import affected, active_modules

class SelectModulesTest(unittest.TestCase):
    def test_isolation(self):
        self.assertEqual(["tv"], affected(["launcher/app/src/Main.java"]))
        self.assertEqual(["connect"], affected(["launcher/connect/build.gradle"]))
        self.assertEqual(["winter"], affected(["addons/winter-cabin/app/src/Main.java"]))
    def test_shared(self):
        for path in ("launcher/connect-common/src/Protocol.java", "launcher/settings.gradle",
                     "launcher/gradle/wrapper/gradle-wrapper.properties"):
            self.assertEqual(["tv", "connect"], affected([path]))
    def test_docs(self):
        self.assertEqual([], affected(["docs/CONNECT.md", "README.md", "wallpapers/README.md"]))
    def test_multiple_and_unknown(self):
        self.assertEqual(["tv", "winter"], affected(["launcher/app/build.gradle", "addons/winter-cabin/app/build.gradle"]))
        self.assertEqual(["tv", "connect", "winter"], affected([".github/workflows/validate.yml"]))
        self.assertEqual(["tv", "connect", "winter"], affected(["new-shared-file"]))
        self.assertEqual(["tv", "connect", "winter"], affected(["gradle/libs.versions.toml"]))

class AcceptanceScopeTest(unittest.TestCase):
    def test_acceptance_excludes_winter(self):
        self.assertEqual([], affected(['addons/winter-cabin/app/src/Main.java'], include_winter=False))
        self.assertEqual(['tv'], affected(['launcher/app/build.gradle','addons/winter-cabin/app/build.gradle'], include_winter=False))
        for path in ('.github/workflows/validate.yml','gradle/libs.versions.toml','unknown'):
            self.assertEqual(['tv','connect'], affected([path], include_winter=False))
    def test_fallback_scope(self):
        self.assertEqual(('tv','connect'), active_modules(False))
        self.assertEqual(('tv','connect','winter'), active_modules(True))
    def test_other_branches_unchanged(self):
        self.assertEqual(['winter'], affected(['addons/winter-cabin/app/src/Main.java']))

if __name__ == "__main__":
    unittest.main()
