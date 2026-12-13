import unittest
from dependency_evidence_review import summarize,CONFIGS

def sample():
    coordinate={"group":"example","name":"lib","version":"1"}
    inventories=[{"schema":2,"module":":app","configuration":c,"components":[coordinate.copy()]} for c in CONFIGS]
    evidence={"schema":1,"module":":app","binaries":[dict(coordinate,configuration=c,file="lib-1.jar",bytes=100,sha256="a"*64) for c in CONFIGS],
              "poms":[dict(coordinate,status="declared-needs-review",sha256="b"*64,licenses=[{"name":"MIT"}])]}
    return inventories,evidence

class EvidenceReviewTest(unittest.TestCase):
    def test_observations_not_approval(self):
        inv,e=sample()
        report=summarize(inv,e)
        self.assertEqual(1,report["unique_coordinates"])
        self.assertEqual(2,report["binary_observations"])
        self.assertEqual("required",report["license_review"])
        self.assertEqual("pending",report["independent_checksum_verification"])
    def test_conflicting_digests(self):
        inv,e=sample()
        e["binaries"][1]["sha256"]="c"*64
        with self.assertRaises(ValueError):summarize(inv,e)
    def test_missing_and_duplicate_pom(self):
        inv,e=sample()
        e["poms"]=[]
        with self.assertRaises(ValueError):summarize(inv,e)
        inv,e=sample()
        e["poms"]*=2
        with self.assertRaises(ValueError):summarize(inv,e)
    def test_missing_binary_reported_not_invented(self):
        inv,e=sample()
        e["binaries"]=[]
        self.assertEqual(["example:lib:1"],summarize(inv,e)["without_binary_observation"][CONFIGS[0]])
    def test_empty_graph(self):
        inv,e=sample()
        for row in inv:row["components"]=[]
        e["poms"]=[];e["binaries"]=[]
        self.assertEqual(0,summarize(inv,e)["unique_coordinates"])
