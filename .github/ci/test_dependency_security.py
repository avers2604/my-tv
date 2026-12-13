import unittest
from dependency_sbom import build, FNL_REF
from dependency_osv import scan

def inventory():
    return {"schema":2,"configuration":"releaseRuntimeClasspath","components":[
        {"group":"example","name":"a","version":"1","direct":True},
        {"group":"example","name":"b","version":"2","direct":False}],
        "edges":{"@root":["example:a:1"],"example:a:1":["example:b:2"],"example:b:2":[]}}

class DependencySecurityTest(unittest.TestCase):
    def test_graph_and_vendored_scope(self):
        bom,queue=build(inventory(),"tv","abc")
        self.assertEqual("1.5",bom["specVersion"])
        edges={x["ref"]:x["dependsOn"] for x in bom["dependencies"]}
        self.assertEqual(["pkg:maven/example/b@2"],edges["pkg:maven/example/a@1"])
        self.assertIn(FNL_REF,edges["mytv:tv"])
        self.assertEqual(2,sum(x["status"]=="needs-review" for x in queue))
        other,_=build(inventory(),"connect","abc")
        self.assertNotIn(FNL_REF,[x["bom-ref"] for x in other["components"]])
    def test_incomplete_graph_fails(self):
        data=inventory()
        del data["edges"]["example:b:2"]
        with self.assertRaises(ValueError):
            build(data,"tv","abc")
    def test_paginated_scan(self):
        bom,_=build(inventory(),"connect","abc")
        responses=iter([{"results":[{"vulns":[{"id":"OSV-test"}],"next_page_token":"next"},{}]},
            {"results":[{"vulns":[{"id":"OSV-test2"}]}]}])
        report=scan(bom,lambda _:next(responses))
        self.assertEqual("findings",report["status"])
        self.assertEqual(2,len(report["findings"]))
    def test_incomplete_scan_fails(self):
        bom,_=build(inventory(),"connect","abc")
        with self.assertRaises(ValueError):
            scan(bom,lambda _:{"results":[]})
    def test_no_matches(self):
        bom,_=build(inventory(),"winter","abc")
        self.assertEqual("no-known-matches",scan(bom,lambda _:{"results":[{},{}]})["status"])

    def test_malformed_osv_not_clean(self):
        bom,_=build(inventory(),"connect","abc")
        for bad in ({"error":"unavailable"},{"vulns":None},{"vulns":[{"id":""}]},
                    {"vulns":[{"id":5}]},{"next_page_token":123}):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                scan(bom,lambda _ : {"results":[bad,{}]})
    def test_empty_inventory_not_clean(self):
        with self.assertRaises(ValueError):
            scan({"bomFormat":"CycloneDX","components":[]},lambda _: {})

    def test_confirmed_empty_winter_inventory(self):
        empty={"schema":2,"module":":app","configuration":"releaseRuntimeClasspath",
               "components":[],"edges":{"@root":[]}}
        bom,_=build(empty,"winter","abc")
        def never_send(_):
            self.fail("Empty graph must not query OSV")
        report=scan(bom,never_send,inventory=empty,module="winter")
        self.assertEqual("not-applicable",report["status"])
        self.assertEqual(0,report["queries"])
        self.assertEqual([],report["findings"])
        for bad in (None, {**empty,"edges":{}}, {**empty,"components":[{}]},
                    {**empty,"configuration":"debugRuntimeClasspath"}):
            with self.subTest(bad=bad),self.assertRaises(ValueError):
                scan(bom,never_send,inventory=bad,module="winter")
        with self.assertRaises(ValueError):
            scan(bom,never_send,inventory=empty,module="connect")
        bom["dependencies"]=[]
        with self.assertRaises(ValueError):
            scan(bom,never_send,inventory=empty,module="winter")
