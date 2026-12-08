#!/usr/bin/env python3
"""Run in the j2me-metadata-db repo: checks every cover/screenshot named in metadata.json.gz exists, then writes version.json."""
import gzip, json, os, sys, datetime

d = json.load(gzip.open("metadata.json.gz"))
covers = set(os.listdir("covers")) if os.path.isdir("covers") else set()
shots = set(os.listdir("screenshots")) if os.path.isdir("screenshots") else set()
missing = []
for k, e in d.get("h", {}).items():
    if e.get("c") and e["c"] not in covers:
        missing.append("cover " + e["c"])
    if e.get("s") and e["s"] not in shots:
        missing.append("screenshot " + e["s"])
if missing:
    print("Missing files (%d):" % len(missing))
    print("\n".join(sorted(set(missing))[:50]))
    sys.exit(1)
ver = datetime.datetime.now(datetime.timezone.utc).strftime("%Y.%m.%d.%H%M")
json.dump({"version": ver}, open("version.json", "w"))
print("ok, version", ver, "entries", len(d.get("h", {})))
