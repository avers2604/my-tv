"""Opt-in advisory lookup of resolved public Maven coordinates and vendored source revision.
No app/user data. Unknown coverage or transport failure is never reported as a clean scan.
"""
import argparse
import json
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import URLError

URL = "https://api.osv.dev/v1/querybatch"

def queries(bom):
    if bom.get("bomFormat") != "CycloneDX":
        raise ValueError("Expected CycloneDX")
    result = []
    for c in bom["components"]:
        if c["purl"].startswith("pkg:maven/"):
            query = {"package":{"ecosystem":"Maven","name":c["group"]+":"+c["name"]},"version":c["version"]}
        elif c["purl"] == "pkg:github/auburn/fastnoiselite@785f37a9ad76e283586a379675085f2063ae03f7":
            query = {"commit":c["version"]}
        else:
            raise ValueError("Unsupported component: " + c["purl"])
        result.append((c["purl"],query))
    if not result or len({ref for ref,_ in result})!=len(result):
        raise ValueError("Empty or duplicate advisory inventory")
    return result

def post(payload):
    req=Request(URL,data=json.dumps(payload).encode(),headers={"Content-Type":"application/json","User-Agent":"MyTV-CI-dependency-review"},method="POST")
    with urlopen(req, timeout=30) as response:
        raw=response.read(4*1024*1024+1)
        if len(raw)>4*1024*1024:
            raise ValueError("OSV response exceeds cap")
        return json.loads(raw)

def confirmed_empty(bom, inventory, module):
    """Only the currently dependency-free Winter runtime, corroborated by Gradle."""
    if module!="winter" or not isinstance(inventory,dict):
        return False
    if (inventory.get("schema")!=2 or inventory.get("module")!=":app"
            or inventory.get("configuration")!="releaseRuntimeClasspath"
            or inventory.get("components")!=[] or inventory.get("edges")!={"@root":[]}):
        return False
    metadata=bom.get("metadata",{})
    root=metadata.get("component",{}) if isinstance(metadata,dict) else {}
    return (bom.get("bomFormat")=="CycloneDX" and bom.get("specVersion")=="1.5"
            and isinstance(root,dict) and root.get("type")=="application"
            and root.get("bom-ref")=="mytv:winter"
            and bom.get("components")==[]
            and bom.get("dependencies")==[{"ref":"mytv:winter","dependsOn":[]}])

def scan(bom, send=post, *, inventory=None, module=None):
    if confirmed_empty(bom,inventory,module):
        return {"status":"not-applicable","queries":0,"findings":[],
                "coverage":"Confirmed empty Winter release runtime Maven graph; excludes Android OS, build and test dependencies"}
    findings=[]
    entries=queries(bom)
    for start in range(0,len(entries),50):
        batch=entries[start:start+50]
        pending=[(ref,dict(q)) for ref,q in batch]
        seen={}
        for page in range(10):
            if not pending:
                break
            response=send({"queries":[q for _,q in pending]})
            results=response.get("results")
            if not isinstance(results,list) or len(results)!=len(pending):
                raise ValueError("Incomplete OSV batch response")
            following=[]
            for (ref,q),result in zip(pending,results):
                if not isinstance(result,dict) or set(result)-{"vulns","next_page_token"}:
                    raise ValueError("Invalid OSV result")
                vulns=result.get("vulns",[])
                if not isinstance(vulns,list):
                    raise ValueError("Invalid OSV advisory list")
                for v in vulns:
                    if not isinstance(v,dict) or not isinstance(v.get("id"),str) or not v["id"].strip():
                        raise ValueError("Invalid OSV advisory identifier")
                    seen[(ref,v["id"])]=v.get("modified")
                token=result.get("next_page_token")
                if token is not None and not isinstance(token,str):
                    raise ValueError("Invalid OSV page token")
                if token:
                    if token==q.get("page_token"):
                        raise ValueError("Repeated OSV page")
                    following.append((ref,{**q,"page_token":token}))
            pending=following
        if pending:
            raise ValueError("OSV pagination incomplete")
        findings.extend({"component":ref,"id":vid,"modified":modified}
                        for (ref,vid),modified in sorted(seen.items()))
    return {"status":"findings" if findings else "no-known-matches",
            "queries":len(entries),"findings":findings,
            "coverage":"OSV indexed records only; not a complete security audit"}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bom",type=Path)
    parser.add_argument("--module",choices=["tv","connect","winter"])
    args=parser.parse_args()
    output=args.bom.with_name("osv-review.json")
    try:
        inventory=json.loads(args.bom.with_name("releaseRuntimeClasspath.json").read_text()) if args.module else None
        report=scan(json.loads(args.bom.read_text()),inventory=inventory,module=args.module)
    except (OSError,ValueError,KeyError,TypeError,URLError) as exc:
        output.write_text(json.dumps({"status":"incomplete","error":str(exc)},indent=2)+"\n")
        print("OSV incomplete:",str(exc)[:500])
        raise SystemExit("OSV scan incomplete")
    output.write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps(report,ensure_ascii=True))
    if report["findings"]:
        raise SystemExit("Known advisory matches: review before release")

if __name__=="__main__":
    main()
