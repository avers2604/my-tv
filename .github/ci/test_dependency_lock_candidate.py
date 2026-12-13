import unittest
from dependency_lock_candidate import candidate

def inventory(config, rows):
    return {"schema":2,"module":":app","configuration":config,"components":[
        {"group":g,"name":n,"version":v,"direct":False} for g,n,v in rows]}

class LockCandidateTest(unittest.TestCase):
    def test_exact_selected_versions(self):
        runtime=inventory("releaseRuntimeClasspath",[("g","x","1"),("g","z","2")])
        compile=inventory("releaseCompileClasspath",[("g","x","1"),("g","z","3")])
        self.assertEqual(["g:x:1=releaseCompileClasspath,releaseRuntimeClasspath",
            "g:z:2=releaseRuntimeClasspath","g:z:3=releaseCompileClasspath","empty="],
            candidate(runtime,compile).splitlines()[2:])
    def test_empty_configuration(self):
        self.assertIn("empty=releaseCompileClasspath",candidate(
            inventory("releaseRuntimeClasspath",[("g","x","1")]),
            inventory("releaseCompileClasspath",[])))
    def test_reject_ambiguous_or_dynamic(self):
        for version in ("1.+","latest.release","[1,2)","1-SNAPSHOT","1\nempty="):
            with self.subTest(version=version),self.assertRaises(ValueError):
                candidate(inventory("releaseRuntimeClasspath",[("g","x",version)]),
                    inventory("releaseCompileClasspath",[]))
        with self.assertRaises(ValueError):
            candidate(inventory("releaseRuntimeClasspath",[("g","x","1"),("g","x","2")]),
                inventory("releaseCompileClasspath",[]))
    def test_wrong_config(self):
        with self.assertRaises(ValueError):
            candidate(inventory("debugRuntimeClasspath",[]),inventory("releaseCompileClasspath",[]))
