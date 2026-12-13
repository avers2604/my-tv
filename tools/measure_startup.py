#!/usr/bin/env python3
"""Manual cold-start timing on one explicitly selected, authorized test TV.
No install, clear-data, default Home change, network, or APK assembly.
"""
import argparse
import json
import re
import statistics
import subprocess
import time

PACKAGE = re.compile(r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+\Z")
ACTIVITY = "com.gathin.tvhome.MainActivity"

def parse_start(output):
    fields = {}
    for line in output.splitlines():
        key, sep, value = line.partition(":")
        if sep:
            fields[key.strip()] = value.strip()
    if fields.get("Status") != "ok" or any(
        marker in output.lower() for marker in ("warning:", "error:", "exception")
    ):
        raise ValueError("Activity did not start cleanly")
    total = fields.get("TotalTime", "")
    if not total.isdecimal() or int(total) <= 0:
        raise ValueError("Missing or invalid TotalTime")
    state = fields.get("LaunchState")
    if state is not None and state.upper() != "COLD":
        raise ValueError("Device did not report a cold launch")
    return int(total)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="ADB serial of your test TV")
    parser.add_argument("--package", default="io.github.avers2604.mytv")
    parser.add_argument("--iterations", type=int, default=5, choices=range(3, 11))
    parser.add_argument("--cold", action="store_true", required=True,
                        help="Explicit consent to force-stop My TV between launches")
    args = parser.parse_args()
    if not PACKAGE.fullmatch(args.package):
        parser.error("Invalid package name")
    def adb(*command):
        result = subprocess.run(["adb", "-s", args.serial, *command],
                                capture_output=True, text=True, timeout=60, check=True)
        return result.stdout + result.stderr
    if not adb("shell", "pm", "path", args.package).strip().startswith("package:"):
        parser.error("My TV package not found")
    results = []
    for _ in range(args.iterations):
        adb("shell", "am", "force-stop", args.package)
        time.sleep(1)
        output = adb("shell", "am", "start", "-W", "-n", args.package + "/" + ACTIVITY)
        results.append(parse_start(output))
        time.sleep(2)
    print(json.dumps({"metric": "am start -W TotalTime ms", "samples_ms": results,
                      "median_ms": statistics.median(results),
                      "min_ms": min(results), "max_ms": max(results)}, indent=2))
if __name__ == "__main__":
    main()
