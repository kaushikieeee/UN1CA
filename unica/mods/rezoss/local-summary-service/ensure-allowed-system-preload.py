#!/usr/bin/env python3
"""Add required preloaded-package exemptions without relying on line-number patches."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

if len(sys.argv) < 3:
    raise SystemExit("usage: ensure-allowed-system-preload.py XML PACKAGE [PACKAGE ...]")
path = Path(sys.argv[1])
with path.open("r", encoding="utf-8", newline="") as stream:
    source = stream.read()
try:
    root = ET.fromstring(source)
except ET.ParseError as exc:
    raise SystemExit(f"invalid allowlist XML {path}: {exc}")
if root.tag != "config":
    raise SystemExit(f"unexpected allowlist root in {path}: {root.tag!r}")
existing = {
    node.get("package")
    for node in root.iter("allowed-system-preload")
    if node.get("package")
}
missing = [package for package in sys.argv[2:] if package not in existing]
if not missing:
    print("preload allowlist already contains all requested packages")
    raise SystemExit(0)
closing = source.rfind("</config>")
if closing < 0:
    raise SystemExit(f"missing </config> in {path}")
insert = "".join(
    f'    <allowed-system-preload package="{package}" />\n'
    for package in missing
)
updated = source[:closing] + insert + source[closing:]
try:
    checked = ET.fromstring(updated)
except ET.ParseError as exc:
    raise SystemExit(f"allowlist update would produce invalid XML: {exc}")
now = {
    node.get("package")
    for node in checked.iter("allowed-system-preload")
    if node.get("package")
}
if any(package not in now for package in sys.argv[2:]):
    raise SystemExit("allowlist update did not add every requested package")
with path.open("w", encoding="utf-8", newline="") as stream:
    stream.write(updated)
print("added to preload allowlist: " + ", ".join(missing))
