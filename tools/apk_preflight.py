#!/usr/bin/env python3
"""Conservative offline identity check of two owner-supplied standalone APKs."""
import argparse
from dataclasses import asdict, dataclass
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys

PACKAGE = re.compile(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+\Z')
DEFAULT_PACKAGE = 'io.github.avers2604.mytv'


def one(pattern, text):
    values = re.findall(pattern, text, re.M)
    if len(values) != 1:
        raise ValueError('missing or ambiguous APK metadata')
    return values[0]


def parse_badging(text):
    line = one(r'^package: ([^\r\n]+)$', text)
    package = one(r"(?:^| )name='([^']+)'(?= |$)", line)
    code = int(one(r"(?:^| )versionCode='([0-9]{1,10})'(?= |$)", line))
    if not PACKAGE.fullmatch(package) or not 0 < code <= 2100000000:
        raise ValueError('unsupported package or version code')
    if re.search(r'(?:^| )(?:split|versionCodeMajor)=', line):
        raise ValueError('split or extended version code not supported')
    # Older aapt2 prints sdkVersion; newer versions call it minSdkVersion.
    minimum = int(one(r"^(?:sdkVersion|minSdkVersion):'([0-9]{1,3})'$", text))
    target = int(one(r"^targetSdkVersion:'([0-9]{1,3})'$", text))
    if not 0 < minimum <= target:
        raise ValueError('invalid SDK metadata')
    return package, code, minimum, target


def parse_signer(text):
    if not re.search(r'^Verifies\s*$', text, re.M) or one(r'^Number of signers: ([0-9]+)$', text) != '1':
        raise ValueError('single verified signer required')
    index, digest = one(r'^Signer #([0-9]+) certificate SHA-256 digest: ([0-9a-fA-F]{64})$', text)
    if index != '1':
        raise ValueError('unexpected signer index')
    return digest.lower()


@dataclass(frozen=True)
class Identity:
    package: str
    version_code: int
    min_sdk: int
    target_sdk: int
    signer_sha256: str
    apk_sha256: str


def sha256(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def execute(args):
    return subprocess.run(args, check=True, capture_output=True, text=True,
                          encoding='utf-8', errors='strict', timeout=60).stdout


def inspect(path, api, aapt2, apksigner, run=execute):
    path = path.resolve(strict=True)
    if not path.is_file():
        raise ValueError('APK must be a regular file')
    before = sha256(path)
    metadata = parse_badging(run([aapt2,'dump','badging',str(path)]))
    signer = parse_signer(run([apksigner,'verify','--verbose','--print-certs',
                              '--min-sdk-version',str(api),'--max-sdk-version',str(api),str(path)]))
    if before != sha256(path):
        raise ValueError('APK changed during inspection')
    return Identity(*metadata, signer, before)


def compare(old, new, package, api):
    reasons = []
    if api < 30 or api < max(old.min_sdk,new.min_sdk): reasons.append('device_api_unsupported')
    if old.package != package or new.package != package: reasons.append('package_mismatch')
    if old.signer_sha256 != new.signer_sha256: reasons.append('signer_mismatch')
    if new.version_code <= old.version_code: reasons.append('version_not_newer')
    if (new.min_sdk,new.target_sdk) != (30,34): reasons.append('candidate_sdk_policy')
    return reasons


def report(old,new,package,api):
    reasons = compare(old,new,package,api)
    return dict(schema=1, api=api, expected_package=package, installed_reference=asdict(old),
                candidate=asdict(new), identity_check='BLOCKED' if reasons else 'MATCH',
                reasons=reasons, acceptance='NOT_RUN')


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--installed-apk',type=Path,required=True,help='Owner-verified copy of currently installed APK')
    parser.add_argument('--candidate-apk',type=Path,required=True)
    parser.add_argument('--api',type=int,required=True,help='Actual device API level')
    parser.add_argument('--package',default=DEFAULT_PACKAGE)
    parser.add_argument('--aapt2',default='aapt2')
    parser.add_argument('--apksigner',default='apksigner')
    args=parser.parse_args()
    if not PACKAGE.fullmatch(args.package) or not 1<=args.api<=999:
        parser.error('Invalid package or API level')
    try:
        old=inspect(args.installed_apk,args.api,args.aapt2,args.apksigner)
        new=inspect(args.candidate_apk,args.api,args.aapt2,args.apksigner)
        result=report(old,new,args.package,args.api)
    except (OSError,ValueError,subprocess.SubprocessError):
        # Do not publish raw tool output, local paths or certificate subject names.
        result=dict(schema=1,api=args.api,expected_package=args.package,identity_check='BLOCKED',
                    reasons=['inspection_unavailable_or_invalid'],acceptance='NOT_RUN')
    print(json.dumps(result,indent=2))
    return 0 if result['identity_check']=='MATCH' else 2


if __name__=='__main__':sys.exit(main())
