#!/usr/bin/env python3
"""Parse `aapt2 dump xmltree --file AndroidManifest.xml` output.
Emits work/triage/parsed.env with ORIGINAL_APP / APPLICATION_NAME_ATTR /
LAUNCHER_ACTIVITY / PAIRIP_ELEMENTS and prints findings."""
import re, sys

path = sys.argv[1] if len(sys.argv) > 1 else "work/triage/manifest-dump.txt"
lines = open(path, encoding="utf-8", errors="replace").read().splitlines()

el_re = re.compile(r"^(\s*)E: ([\w.$-]+) \(line=(\d+)\)")
NS = "http://schemas.android.com/apk/res/android:"
attr_re = re.compile(r'^\s*A: (?:android:)?(?:[\w.]*?/[\w.]*:)?([\w:.-]+)\(0x[0-9a-f]+\)="(.*?)"(?: \(Raw: ".*"\))?\s*$')
attr_res_re = re.compile(r'^\s*A: (?:android:)?(?:[\w.]*?/[\w.]*:)?([\w:.-]+)\(0x[0-9a-f]+\)=@(0x[0-9a-f]+)\s*$')
attr_int_re = re.compile(r'^\s*A: (?:android:)?(?:[\w.]*?/[\w.]*:)?([\w:.-]+)\(0x[0-9a-f]+\)=(?:\(type \S+\))?(-?0x[0-9a-f]+|\d+)\s*$')

def norm(name):
    # aapt2 bisa mencetak URI penuh; setelah replace NS, prefix android: ikut
    # dikonsumsi regex opsional → pastikan key selalu berprefiks android:
    if name.startswith(NS):
        return "android:" + name[len(NS):]
    if ":" not in name:
        return "android:" + name
    return name

tree = []      # flattened nodes: (depth, tag, attrs, children)
stack = []
for ln in lines:
    ln = ln.replace(NS, "android:")
    m = el_re.match(ln)
    if m:
        depth = len(m.group(1)) // 2
        node = {"tag": m.group(2), "attrs": {}, "children": [], "line": int(m.group(3))}
        while stack and stack[-1][0] >= depth:
            stack.pop()
        if stack:
            stack[-1][1]["children"].append(node)
        else:
            tree.append(node)
        stack.append((depth, node))
        continue
    m = attr_re.match(ln) or attr_res_re.match(ln) or attr_int_re.match(ln)
    if m and stack:
        stack[-1][1]["attrs"][norm(m.group(1))] = m.group(2)
        continue

def walk(nodes):
    for n in nodes:
        yield n
        yield from walk(n["children"])

all_nodes = list(walk(tree))

app = next((n for n in all_nodes if n["tag"] == "application"), None)
application_name = app["attrs"].get("android:name", "") if app else ""

original_app = ""
pairip_meta = []
for n in all_nodes:
    if n["tag"] == "meta-data":
        nm = n["attrs"].get("android:name", "")
        if "pairip" in nm.lower():
            pairip_meta.append((nm, n["attrs"].get("android:value", "")))
            if nm == "com.pairip.applicationName":
                original_app = n["attrs"].get("android:value", "")

def has_launcher(node):
    for f in node["children"]:
        if f["tag"] != "intent-filter":
            continue
        actions = [c["attrs"].get("android:name", "") for c in f["children"] if c["tag"] == "action"]
        cats = [c["attrs"].get("android:name", "") for c in f["children"] if c["tag"] == "category"]
        if "android.intent.action.MAIN" in actions and "android.intent.category.LAUNCHER" in cats:
            return True
    return False

launchers = [n["attrs"].get("android:name", "?") for n in all_nodes
             if n["tag"] == "activity" and has_launcher(n)]

pairip_components = [(n["tag"], n["attrs"].get("android:name", "?"))
                     for n in all_nodes
                     if n["tag"] in ("activity", "service", "receiver", "provider", "activity-alias")
                     and "pairip" in n["attrs"].get("android:name", "").lower()]

permissions = [n["attrs"].get("android:name", "") for n in all_nodes if n["tag"] == "uses-permission"]

out = {
    "APPLICATION_NAME_ATTR": application_name,
    "ORIGINAL_APP": original_app,
    "LAUNCHER_ACTIVITY": "|".join(launchers),
    "PAIRIP_META": "|".join(f"{k}={v}" for k, v in pairip_meta),
    "PAIRIP_COMPONENTS": "|".join(f"{t}:{n}" for t, n in pairip_components),
    "PERMISSIONS": "|".join(permissions),
}
for k, v in out.items():
    print(f"{k}={v}")
with open("work/triage/parsed.env", "w") as f:
    for k, v in out.items():
        f.write(f"{k}={v}\n")
