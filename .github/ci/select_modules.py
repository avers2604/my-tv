"""Select affected Android modules from NUL-delimited git diff paths."""
import argparse
import json
import sys

MODULES = ("tv", "connect", "winter")

def active_modules(include_winter=True):
    return MODULES if include_winter else MODULES[:2]

def affected(paths, *, include_winter=True):
    selected = set()
    for path in paths:
        if path.startswith("launcher/app/"):
            selected.add("tv")
        elif path.startswith("launcher/connect/"):
            selected.add("connect")
        elif path.startswith("launcher/"):
            selected.update(("tv", "connect"))
        elif path.startswith("addons/winter-cabin/"):
            selected.add("winter")
        elif path.startswith(".github/workflows/") or path.startswith(".github/ci/"):
            selected.update(MODULES)
        elif path.startswith(("docs/", "wallpapers/")) or path in ("README.md", "LICENSE", ".gitignore"):
            continue
        else:
            # Unknown shared files: fail safe, not silent skip.
            selected.update(MODULES)
    return [module for module in active_modules(include_winter) if module in selected]

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--exclude-winter", action="store_true")
    parser.add_argument("--all", action="store_true", help="Print complete active scope without reading stdin")
    args = parser.parse_args()
    if args.all:
        print(json.dumps(active_modules(not args.exclude_winter), separators=(",", ":")))
        sys.exit(0)
    names = sys.stdin.buffer.read().decode("utf-8", errors="surrogateescape").split("\0")
    selected = affected((name for name in names if name), include_winter=not args.exclude_winter)
    print(json.dumps(selected, separators=(",", ":")))
