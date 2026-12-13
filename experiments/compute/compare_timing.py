"""Compare host-only compute timings. Reject incomplete or divergent results."""
import argparse
import csv
import json
from pathlib import Path
import math
import statistics

CASES=("rgba_1280x720","rgba_1920x1080","rgba_3840x2160",
       "field_mesh_128x128","field_mesh_256x256")
SAMPLES=11

def parse(stream):
    reader=csv.DictReader(stream)
    if reader.fieldnames != ["case","sample","ns","checksum"]:
        raise ValueError("Invalid columns")
    cases={key:{} for key in CASES}
    for row in reader:
        key=row["case"]
        sample,ns,digest=(int(row[name]) for name in ("sample","ns","checksum"))
        if key not in cases or sample not in range(SAMPLES) or sample in cases[key]:
            raise ValueError("Unknown or duplicate sample")
        if ns<=0 or not 0<=digest<=0xffffffff:
            raise ValueError("Invalid timing or checksum")
        cases[key][sample]=(ns,digest)
    if any(len(rows)!=SAMPLES for rows in cases.values()):
        raise ValueError("Incomplete samples")
    return cases

def summary(java,rust):
    rows=[]
    for key in CASES:
        if len({v[1] for v in java[key].values()}|{v[1] for v in rust[key].values()})!=1:
            raise ValueError("Output checksum mismatch: "+key)
        j=sorted(v[0] for v in java[key].values())
        r=sorted(v[0] for v in rust[key].values())
        jm,rm=statistics.median(j),statistics.median(r)
        idx=math.ceil(.95*SAMPLES)-1
        rows.append({"case":key,"java_median_ms":jm/1e6,"rust_median_ms":rm/1e6,
            "java_p95_ms":j[idx]/1e6,"rust_p95_ms":r[idx]/1e6,
            "rust_median_reduction_pct":100*(jm-rm)/jm})
    return {"scope":"host microbenchmark; no Android, JNI, GPU or end-to-end conclusion",
            "samples_per_case":SAMPLES,"results":rows}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("java",type=Path)
    parser.add_argument("rust",type=Path)
    args=parser.parse_args()
    with args.java.open() as j,args.rust.open() as r:
        print(json.dumps(summary(parse(j),parse(r)),indent=2))
if __name__=="__main__":
    main()
