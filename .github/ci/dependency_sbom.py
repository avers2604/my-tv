"""Generate a scoped CycloneDX 1.5 BOM and license review queue from Gradle resolution."""
import argparse
import json
from pathlib import Path
from urllib.parse import quote

FNL_REV = "785f37a9ad76e283586a379675085f2063ae03f7"
FNL_REF = "pkg:github/auburn/fastnoiselite@" + FNL_REV

def purl(row):
    return "pkg:maven/" + "/".join(quote(row[k], safe="") for k in ("group", "name")) + "@" + quote(row["version"], safe="")

def build(inventory, module, revision):
    if module not in ("tv", "connect", "winter"):
        raise ValueError("Unknown module")
    if inventory["schema"] != 2 or inventory["configuration"] != "releaseRuntimeClasspath":
        raise ValueError("Expected complete runtime inventory schema 2")
    root = "mytv:" + module
    components, refs, queue = [], {}, []
    for row in inventory["components"]:
        key = ":".join(row[k] for k in ("group", "name", "version"))
        ref = purl(row)
        if key in refs:
            raise ValueError("Duplicate component: " + key)
        refs[key] = ref
        components.append({"type": "library", "group": row["group"], "name": row["name"],
            "version": row["version"], "bom-ref": ref, "purl": ref})
        queue.append({"component": ref, "status": "needs-review", "license": None,
                      "evidence": None})
    def resolve(key):
        return root if key == "@root" else refs[key]
    edges = {}
    for key, dependencies in inventory["edges"].items():
        edges[resolve(key)] = {resolve(child) for child in dependencies}
    if set(edges) != {root, *refs.values()}:
        raise ValueError("Incomplete dependency graph")
    if module == "tv":
        components.append({"type": "library", "name": "FastNoiseLite", "group": "Auburn",
            "version": FNL_REV, "bom-ref": FNL_REF, "purl": FNL_REF,
            "licenses": [{"license": {"id": "MIT"}}],
            "externalReferences": [{"type": "vcs", "url":
                "https://github.com/Auburn/FastNoiseLite/tree/" + FNL_REV}]})
        edges[root].add(FNL_REF)
        edges[FNL_REF] = set()
        queue.append({"component": FNL_REF, "status": "source-notice-checked", "license": "MIT",
                      "evidence": "docs/third-party/FASTNOISELITE.md; packaged source notice"})
    bom = {"bomFormat": "CycloneDX", "specVersion": "1.5", "version": 1,
        "metadata": {"component": {"type": "application", "name": "My TV " + module,
            "version": revision, "bom-ref": root},
            "properties": [{"name": "mytv:scope", "value": "resolved release runtime Maven components and recorded vendored FastNoiseLite; not an APK scan"}]},
        "components": sorted(components, key=lambda x:x["bom-ref"]),
        "dependencies": [{"ref": key, "dependsOn": sorted(value)} for key,value in sorted(edges.items())]}
    return bom, sorted(queue,key=lambda x:x["component"])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("inventory", type=Path)
    parser.add_argument("--module", required=True, choices=["tv","connect","winter"])
    parser.add_argument("--revision", required=True)
    args = parser.parse_args()
    bom, queue = build(json.loads(args.inventory.read_text()), args.module, args.revision)
    for name, result in (("cyclonedx.json",bom),("license-review.json",queue)):
        args.inventory.with_name(name).write_text(json.dumps(result,indent=2,ensure_ascii=False)+"\n")

if __name__ == "__main__":
    main()
