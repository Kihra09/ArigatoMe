#!/usr/bin/env python3
"""Builds compat/ratings.json from GitHub issues labeled "compat" (created by "Send compatibility report" in the app).
Body lines used: "Hash: <jar hash>" and "Rating: Works well | Has glitches | Broken". One vote per issue."""
import json, os, re, urllib.request

repo = os.environ.get("GITHUB_REPOSITORY", "Kihra09/ArigatoMe")
token = os.environ.get("GITHUB_TOKEN", "")
out = {}
page = 1
while True:
    req = urllib.request.Request(
        "https://api.github.com/repos/%s/issues?labels=compat&state=all&per_page=100&page=%d" % (repo, page),
        headers={"Accept": "application/vnd.github+json", "Authorization": "Bearer " + token, "User-Agent": "arigatome-compat"})
    items = json.load(urllib.request.urlopen(req))
    if not items:
        break
    for it in items:
        if "pull_request" in it:
            continue
        body = it.get("body") or ""
        h = re.search(r"^Hash:\s*([0-9a-fA-F]{8,64})\s*$", body, re.M)
        r = re.search(r"^Rating:\s*(.+?)\s*$", body, re.M)
        if not h or not r:
            continue
        key = {"works well": "w", "has glitches": "g", "broken": "b"}.get(r.group(1).strip().lower())
        if not key:
            continue
        e = out.setdefault(h.group(1).lower(), {"w": 0, "g": 0, "b": 0})
        e[key] += 1
    page += 1
os.makedirs("compat", exist_ok=True)
with open("compat/ratings.json", "w") as f:
    json.dump(out, f, sort_keys=True, separators=(",", ":"))
print("games rated:", len(out))
