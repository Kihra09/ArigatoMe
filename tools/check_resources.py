#!/usr/bin/env python3
"""Fails when Java/XML code points at an R.drawable / R.string / R.layout / R.array / R.xml / R.raw / R.color / R.dimen / R.menu
name that does not exist in app/src/main/res, so a bad rename is caught before the long build."""
import os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main")
RES = os.path.join(ROOT, "res")
have = {}

def add(kind, name):
    have.setdefault(kind, set()).add(name)

for d in os.listdir(RES):
    p = os.path.join(RES, d)
    if not os.path.isdir(p):
        continue
    kind = d.split("-")[0]
    for f in os.listdir(p):
        base = f.rsplit(".", 1)[0]
        if kind == "values":
            if f.endswith(".xml"):
                txt = open(os.path.join(p, f), encoding="utf-8").read()
                for tag, k in (("string", "string"), ("string-array", "array"), ("array", "array"), ("plurals", "plurals"),
                               ("color", "color"), ("dimen", "dimen"), ("style", "style"), ("bool", "bool"), ("integer", "integer")):
                    for m in re.finditer(r"<%s\s+name=\"([^\"]+)\"" % tag, txt):
                        add(k, m.group(1).replace(".", "_"))
        else:
            k = {"drawable": "drawable", "mipmap": "mipmap", "layout": "layout", "menu": "menu", "xml": "xml",
                 "raw": "raw", "anim": "anim", "color": "color"}.get(kind)
            if k:
                add(k, base)
                if k == "drawable":
                    add("mipmap", base)

# names that come from Gradle resValue or from libraries
for n in ("app_name",):
    add("string", n)
bad = []
pat = re.compile(r"\bR\.(drawable|string|layout|array|xml|raw|color|menu|anim|plurals|mipmap)\.([A-Za-z0-9_]+)")
for dp, _, fs in os.walk(os.path.join(ROOT, "java")):
    for f in fs:
        if not f.endswith(".java"):
            continue
        path = os.path.join(dp, f)
        for ln, line in enumerate(open(path, encoding="utf-8", errors="ignore"), 1):
            if "android.R." in line:
                line = line.replace("android.R.", "ANDROID_R.")
            for m in pat.finditer(line):
                if m.group(2) not in have.get(m.group(1), set()):
                    bad.append("%s:%d  R.%s.%s" % (os.path.relpath(path, ROOT), ln, m.group(1), m.group(2)))
ref = re.compile(r"@(drawable|string|layout|array|xml|raw|color|menu|anim|mipmap)/([A-Za-z0-9_]+)")
for dp, _, fs in os.walk(RES):
    for f in fs:
        if not f.endswith(".xml"):
            continue
        path = os.path.join(dp, f)
        for ln, line in enumerate(open(path, encoding="utf-8", errors="ignore"), 1):
            for m in ref.finditer(line):
                if m.group(2) not in have.get(m.group(1), set()) and not m.group(2).startswith("nnf_"):
                    bad.append("%s:%d  @%s/%s" % (os.path.relpath(path, ROOT), ln, m.group(1), m.group(2)))
if bad:
    print("Missing resources:")
    print("\n".join(sorted(set(bad))))
    sys.exit(1)
print("Resource references OK")
