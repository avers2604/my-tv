"""Cross-check observed evidence with resolved inventory; no license/hash approvals."""
import argparse
import collections
import json
from pathlib import Path
import re

CONFIGS=("releaseRuntimeClasspath","releaseCompileClasspath")
HEX=re.compile(r"[0-9a-f]{64}\Z")
def coord(row):
    fields=tuple(row[k] for k in ("group","name","version"))
    if not all(isinstance(s,str) and s for s in fields):
        raise ValueError("Invalid coordinate")
    return fields

def summarize(inventories,evidence):
    if len(inventories)!=2 or evidence.get("schema")!=1:
        raise ValueError("Evidence scope mismatch")
    expected={}
    for config,inventory in zip(CONFIGS,inventories):
        if (inventory.get("schema")!=2 or inventory.get("configuration")!=config
                or inventory.get("module")!=evidence.get("module")):
            raise ValueError("Inventory scope mismatch")
        expected[config]={coord(row) for row in inventory["components"]}
    union=set.union(*expected.values())
    poms={}
    binary_keys={}
    identical_repeats=0
    hashed={config:set() for config in CONFIGS}
    observed=collections.defaultdict(set)
    for row in evidence["binaries"]:
        key=coord(row)
        config=row["configuration"]
        name=row["file"]
        if (config not in expected or key not in expected[config]
                or not isinstance(name,str) or not name or "/" in name or "\\" in name
                or not HEX.fullmatch(row["sha256"]) or type(row["bytes"]) is not int or row["bytes"]<=0):
            raise ValueError("Unexpected or invalid binary evidence")
        identity=(config,key,name)
        fingerprint=(row["sha256"],row["bytes"])
        if identity in binary_keys:
            if binary_keys[identity]!=fingerprint:
                raise ValueError("Conflicting duplicate binary evidence")
            identical_repeats+=1
            continue
        binary_keys[identity]=fingerprint
        hashed[config].add(key)
        observed[(key,name)].add((row["sha256"],row["bytes"]))
    if any(len(values)!=1 for values in observed.values()):
        raise ValueError("Same artifact differs across configurations")
    states={"missing-or-unresolved","unreadable-pom","no-direct-license-declaration","declared-needs-review"}
    for row in evidence["poms"]:
        key=coord(row)
        status=row["status"]
        if key not in union or key in poms or status not in states:
            raise ValueError("Unexpected or duplicate POM evidence")
        if status!="missing-or-unresolved" and not HEX.fullmatch(row["sha256"]):
            raise ValueError("Invalid POM digest")
        licenses=row["licenses"]
        if not isinstance(licenses,list) or (status=="declared-needs-review")!=bool(licenses):
            raise ValueError("Inconsistent license declaration")
        poms[key]=status
    if set(poms)!=union:
        raise ValueError("Missing POM evidence rows")
    return {"scope":"Observed release compile/runtime evidence; not approved or verified against publisher",
            "unique_coordinates":len(union),"binary_observations":len(binary_keys),
            "identical_binary_repeats":identical_repeats,
            "pom_status_counts":dict(sorted(collections.Counter(poms.values()).items())),
            "without_binary_observation":{config:[":".join(key) for key in sorted(expected[config]-hashed[config])]
                                          for config in CONFIGS},
            "license_review":"required" if union else "no-Maven-coordinates",
            "independent_checksum_verification":"pending" if union else "not-applicable"}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    args=parser.parse_args()
    def read(name):return json.loads((args.directory/name).read_text())
    report=summarize([read(config+".json") for config in CONFIGS],read("artifact-evidence.json"))
    (args.directory/"evidence-summary.json").write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps(report,ensure_ascii=True))

if __name__=="__main__":main()
