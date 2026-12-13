#!/usr/bin/env python3
"""Read-only technical inventory of one authorized ADB device; no acceptance verdict."""
import argparse
import json
import re
import subprocess

PACKAGE = re.compile(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+\Z')
PROPS = {'manufacturer':'ro.product.manufacturer','model':'ro.product.model',
         'device':'ro.product.device','hardware':'ro.hardware','android':'ro.build.version.release',
         'build_id':'ro.build.id','security_patch':'ro.build.version.security_patch'}

def number(value):
    return int(value) if re.fullmatch(r'[0-9]{1,10}',value) else None

def parse_size(value):
    return {key:[int(w),int(h)] for label,key in [('Physical','reported_physical'),('Override','override')]
            for w,h in re.findall(r'^'+label+r' size: ([0-9]{1,5})x([0-9]{1,5})\s*$',value,re.M) if int(w)>0 and int(h)>0}

def parse_mem(value):
    match=re.search(r'^MemTotal:\s+([0-9]{1,12}) kB\s*$',value,re.M)
    return int(match.group(1)) if match else None

def parse_package(value):
    result={}
    code=re.search(r'^\s*versionCode=([0-9]{1,12})(?:\s|$)',value,re.M)
    name=re.search(r'^\s*versionName=([A-Za-z0-9._+\-]{1,80})\s*$',value,re.M)
    if code:result['version_code']=int(code.group(1))
    if name:result['version_name']=name.group(1)
    return result

def collect(shell,package):
    if not PACKAGE.fullmatch(package):raise ValueError('Invalid package name')
    def read(*args):
        value=shell(*args)
        return value.strip() if isinstance(value,str) else ''
    def prop(name):
        value=read('getprop',name)
        return value if re.fullmatch(r'[A-Za-z0-9 ._+()\-]{1,100}',value) else None
    result={key:prop(name) for key,name in PROPS.items()}
    api=number(read('getprop','ro.build.version.sdk'))
    gl=number(read('getprop','ro.opengles.version'))
    ram=read('getprop','ro.config.low_ram').lower()
    known={'arm64-v8a','armeabi-v7a','armeabi','x86','x86_64','riscv64'}
    abi=read('getprop','ro.product.cpu.abilist') or read('getprop','ro.product.cpu.abi')
    result.update(api=api,api_eligible=None if api is None else api>=30,
        abis=[x for x in abi.split(',') if x in known],
        gles_advertised=[gl>>16,gl&65535] if gl is not None and 0<gl<=0xffffffff else None,
        low_ram_property={'true':True,'false':False}.get(ram),
        mem_total_kib=parse_mem(read('cat','/proc/meminfo')),
        display_size=parse_size(read('wm','size')),
        installed_package=package,installed_version=parse_package(read('dumpsys','package',package)),
        acceptance='NOT_RUN',scope='Reported properties only; not GPU driver, panel resolution, signature or application compatibility')
    return result

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--serial',required=True,help='Authorized ADB target (not included in output)')
    parser.add_argument('--package',default='io.github.avers2604.mytv')
    args=parser.parse_args()
    if not PACKAGE.fullmatch(args.package):parser.error('Invalid package name')
    def adb(*command):
        try:
            r=subprocess.run(['adb','-s',args.serial,*command],capture_output=True,text=True,timeout=15,check=True)
            return r.stdout
        except (OSError,subprocess.SubprocessError):return ''
    if adb('get-state').strip()!='device':parser.error('ADB target unavailable or unauthorized')
    print(json.dumps(collect(lambda *cmd:adb('shell',*cmd),args.package),indent=2,ensure_ascii=False))

if __name__=='__main__':main()
