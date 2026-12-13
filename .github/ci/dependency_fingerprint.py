"""Detect drift against previously observed artifacts, not publisher authentication."""
import argparse
import hashlib
import json
from pathlib import Path
import re

HEX = re.compile(r'[0-9a-f]{64}\Z')

def fingerprint(evidence):
    if evidence.get('schema') != 1:
        raise ValueError('Unsupported evidence schema')
    rows = {}
    for kind, field in (('binary','binaries'),('pom','poms')):
        for row in evidence[field]:
            identity = (kind, *(row[k] for k in ('group','name','version','file') if k in row))
            digest = row.get('sha256')
            if len(identity)!=5 or not all(isinstance(s,str) and s for s in identity) or not isinstance(digest,str) or not HEX.fullmatch(digest):
                raise ValueError('Incomplete artifact evidence')
            if identity in rows and rows[identity]!=digest:
                raise ValueError('Conflicting artifact digests')
            rows[identity]=digest
    if not rows:
        raise ValueError('Empty artifact evidence')
    canonical=json.dumps(sorted((*key,digest) for key,digest in rows.items()),ensure_ascii=True,separators=(',',':')).encode('ascii')
    return {'records':len(rows),'sha256':hashlib.sha256(canonical).hexdigest()}

def verify(evidence, baseline):
    actual=fingerprint(evidence)
    if actual!={key:baseline[key] for key in ('records','sha256')}:
        raise ValueError('Observed artifact baseline changed: '+json.dumps(actual))
    return actual

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('evidence',type=Path)
    parser.add_argument('--baseline',required=True,type=Path)
    args=parser.parse_args()
    result=verify(json.loads(args.evidence.read_text()),json.loads(args.baseline.read_text()))
    print(json.dumps({'status':'observed-baseline-match',**result,'publisher_verification':'pending'}))

if __name__=='__main__':main()
