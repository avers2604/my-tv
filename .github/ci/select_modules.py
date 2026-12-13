"""Select affected Android modules from NUL-delimited git diff paths."""
import json
import sys

MODULES = ("tv", "connect", "winter")
def affected(paths):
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
    return [module for module in MODULES if module in selected]

if __name__ == "__main__":
    names = sys.stdin.buffer.read().decode("utf-8", errors="surrogateescape").split("\0")
    selected = affected(name for name in names if name)
    print(json.dumps(selected, separators=(",", ":")))
