"""Generate review-only Gradle lockfile candidate from selected graph, never activate it."""
import argparse
import json
from pathlib import Path
import re

CONFIGS=("releaseRuntimeClasspath","releaseCompileClasspath")
TOKEN=re.compile(r"[A-Za-z0-9][A-Za-z0-9_.+\-]*\Z")

def candidate(runtime,compile):
    configurations={}
    by_component={}
    module=runtime.get("module")
    for expected,inventory in zip(CONFIGS,(runtime,compile)):
        if inventory.get("schema")!=2 or inventory.get("configuration")!=expected or not module or inventory.get("module")!=module:
            raise ValueError("Inventory scope mismatch")
        seen=set()
        for row in inventory["components"]:
            group,name,version=(row[k] for k in ("group","name","version"))
            if not all(isinstance(s,str) and TOKEN.fullmatch(s) for s in (group,name,version)):
                raise ValueError("Invalid selected coordinate")
            if "+" in version or version.lower().startswith("latest.") or version.upper().endswith("-SNAPSHOT"):
                raise ValueError("Non-reproducible selected version")
            if (group,name) in seen:
                raise ValueError("Multiple selected versions within a configuration")
            seen.add((group,name))
            by_component.setdefault(f"{group}:{name}:{version}",set()).add(expected)
        configurations[expected]=bool(seen)
    lines=["# REVIEW CANDIDATE ONLY - not an approved lockfile",
           "# Scope: selected release compile/runtime configurations"]
    lines.extend(key+"="+",".join(sorted(value)) for key,value in sorted(by_component.items()))
    lines.append("empty="+",".join(sorted(k for k,v in configurations.items() if not v)))
    return "\n".join(lines)+"\n"

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory",type=Path)
    args=parser.parse_args()
    runtime,compile=[json.loads((args.directory/(name+".json")).read_text()) for name in CONFIGS]
    (args.directory/"gradle.lockfile.candidate").write_text(candidate(runtime,compile))

if __name__=="__main__":
    main()
