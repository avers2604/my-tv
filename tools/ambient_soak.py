#!/usr/bin/env python3
"""Read-only, local ADB memory/thermal samples; no automatic acceptance verdict."""
import argparse
import json
import re
import subprocess
import sys
import time

PACKAGE = re.compile(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+\Z')
DEFAULT_PACKAGE = 'io.github.avers2604.mytv'


def number(pattern, text):
    matches = re.findall(pattern, text or '', re.M)
    return int(matches[0]) if len(matches) == 1 else None


def parse_pid(text):
    value = (text or '').strip()
    return int(value) if re.fullmatch(r'[1-9][0-9]{0,9}', value) else None


def parse_memory(text, pid, package):
    text = text or ''
    headers = re.findall(r'^\s*\*\* MEMINFO in pid ([0-9]+) \[([^\]]+)\] \*\*\s*$', text, re.M)
    if headers != [(str(pid), package)]:
        return None
    pss = number(r'^\s*TOTAL PSS:\s*([0-9]{1,12})(?=\s|$)', text)
    if pss is None:
        return None
    rss = number(r'(?:^|[ \t])TOTAL RSS:[ \t]*([0-9]{1,12})(?=\s|$)', text)
    return {'pss_kib': pss, 'rss_kib': rss}


def sample(shell, package):
    if not PACKAGE.fullmatch(package):
        raise ValueError('Invalid package name')
    row = dict(state='process_unavailable', pss_kib=None, rss_kib=None,
               available_kib=None, thermal_status=None)
    pid = parse_pid(shell('pidof', package))
    if pid is None:
        return None, row
    memory = parse_memory(shell('dumpsys', 'meminfo', str(pid)), pid, package)
    row['available_kib'] = number(r'^MemAvailable:[ \t]+([0-9]{1,12}) kB[ \t]*$', shell('cat', '/proc/meminfo'))
    row['thermal_status'] = number(r'^\s*Thermal Status:[ \t]*([0-6])[ \t]*$', shell('dumpsys', 'thermalservice'))
    if parse_pid(shell('pidof', package)) != pid:
        row['state'] = 'process_changed_during_sample'
        return None, row
    row['state'] = 'memory_unavailable' if memory is None else 'ok'
    if memory is not None:
        row.update(memory)
    return pid, row


def run(shell, package, minutes, interval, output, now=time.monotonic, sleep=time.sleep):
    if not PACKAGE.fullmatch(package) or minutes not in (30, 480, 1440) or not 30 <= interval <= 300:
        raise ValueError('Invalid soak parameters')
    def emit(**row):
        print(json.dumps(row), file=output, flush=True)
    emit(type='header', schema=1, package=package, planned_minutes=minutes, interval_s=interval)
    start = now()
    deadline = start + minutes * 60
    due = start
    previous = None
    count = 0
    status = 'completed'
    try:
        while due <= deadline:
            if due > now():
                sleep(due - now())
            at = now()
            if at > deadline and count:
                break
            pid, row = sample(shell, package)
            changed = None if pid is None or previous is None else pid != previous
            if pid is not None:
                previous = pid
            count += 1
            emit(type='sample', elapsed_s=round(at-start, 3), observed_process_change=changed, **row)
            due = at + interval
            if due < now():
                due = now() + interval
        if now() < deadline:
            sleep(deadline-now())
    except KeyboardInterrupt:
        status = 'interrupted'
    emit(type='footer', status=status, elapsed_s=round(now()-start, 3), samples=count,
         acceptance='NOT_EVALUATED')
    return status


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--serial', required=True, help='Authorized ADB target; omitted from report')
    parser.add_argument('--package', default=DEFAULT_PACKAGE)
    parser.add_argument('--minutes', type=int, required=True, choices=(30, 480, 1440))
    parser.add_argument('--interval', type=int, default=60, choices=range(30, 301))
    args = parser.parse_args()
    if not PACKAGE.fullmatch(args.package):
        parser.error('Invalid package name')
    def adb(*command):
        try:
            result = subprocess.run(['adb', '-s', args.serial, *command], capture_output=True,
                                    text=True, errors='replace', timeout=10, check=True)
            return result.stdout
        except (OSError, subprocess.SubprocessError):
            return None
    if (adb('get-state') or '').strip() != 'device':
        parser.error('ADB target unavailable or unauthorized')
    return 0 if run(lambda *cmd: adb('shell', *cmd), args.package, args.minutes,
                    args.interval, sys.stdout) == 'completed' else 130


if __name__ == '__main__':
    sys.exit(main())
