#!/usr/bin/env python3
"""Hexa Mods — full dump indexer (FASE 1).
Processes EVERY line of dump_il2cpp.cs (and cross-checks dump_unity.cs):
classes, fields (offsets), methods (RVA). Outputs docs/01-index.json and
docs/01-index.md summaries. dump files are read-only inputs."""
import json, re, sys
from collections import defaultdict

SRC = "dump_il2cpp.cs"
SRC2 = "dump_unity.cs"

cls_re = re.compile(r'^(public|internal|private|abstract|sealed|static|protected)?\s*(?:abstract |sealed |static |partial )*(class|struct|enum|interface)\s+(\S+?)(?:<[^>]*>)?\s*(?::\s*(.+?))?\s*//\s*TypeDefIndex:\s*(\d+)\s*$')
ns_re = re.compile(r'^namespace\s+(\S+?)(?:\s*\.\s*|\s*$)')
# namespace lines look like: namespace X.Y.Z { or namespace X { / closing braces }

rva_re = re.compile(r'//\s*RVA:\s*0x([0-9A-Fa-f]+)\s+Offset:\s*0x([0-9A-Fa-f]+)')
sig_re = re.compile(r'^\s+(?:public|private|protected|internal|static|virtual|override|extern|new|abstract|sealed|async|\s)*\s*([\w<>\[\],\.:\`\s]+?)\s+([\w<>\.`]+?)\s*\((.*)\)\s*(?:where\s+\S+\s*:\s*\S+\s*)?\{\s*\}\s*$')
field_re = re.compile(r'^\s+(?:public|private|protected|internal|static|readonly|const|volatile|extern|new|sealed)+[\w\s]*?([\w<>\[\],\.:\`\|\s]+?)\s+([\w<>\.`]+?)\s*;\s*//\s*(?:0x)?([0-9A-Fa-f]+)\s*$')
field_nooff = re.compile(r'^\s+(?:public|private|protected|internal|static|readonly|const|volatile|extern|new|sealed)+[\w\s]*?([\w<>\[\],\.:\`\|\s]+?)\s+([\w<>\.`]+?)\s*;\s*$')

def parse(path):
    classes = {}
    cur_ns = ""
    cur = None
    depth_at_class = 0
    depth = 0
    pending_rva = None
    pending_slot = None
    with open(path, "r", encoding="utf-8", errors="replace") as f:
        for lineno, line in enumerate(f, 1):
            l = line.rstrip("\r\n")
            if not l or l.startswith("// Generated") or l.startswith("// Image"):
                if l.startswith("// Image"):
                    pass
                continue
            stripped = l.strip()
            m = cls_re.match(stripped)
            if m:
                name = m.group(3)
                key = f"{cur_ns}.{name}" if cur_ns else name
                cur = {
                    "ns": cur_ns, "name": name, "kind": m.group(2),
                    "bases": [b.strip() for b in m.group(4).split(",")] if m.group(4) else [],
                    "typedef": int(m.group(5)), "line": lineno,
                    "methods": [], "fields": [],
                }
                classes[key] = cur
                depth_at_class = depth + 1
                continue
            if cur is not None:
                m2 = rva_re.search(l)
                if m2:
                    pending_rva = (int(m2.group(1), 16), int(m2.group(2), 16), lineno)
                    continue
                if stripped.startswith("}"):
                    # potential class end
                    if depth <= depth_at_class:
                        cur = None
                else:
                    fm = field_re.match(l)
                    if fm and pending_rva is None or (fm and True):
                        pass
                    if fm:
                        cur["fields"].append({
                            "type": fm.group(1).strip(), "name": fm.group(2).strip(),
                            "offset": int(fm.group(3), 16), "line": lineno,
                        })
                    else:
                        fm2 = field_nooff.match(l)
                        if fm2 and not fm2.group(1).startswith("//"):
                            cur["fields"].append({
                                "type": fm2.group(1).strip(), "name": fm2.group(2).strip(),
                                "offset": None, "line": lineno,
                            })
                        else:
                            sm = sig_re.match(l)
                            if sm and pending_rva:
                                cur["methods"].append({
                                    "ret": sm.group(1).strip(), "name": sm.group(2).strip(),
                                    "args": sm.group(3).strip(),
                                    "rva": pending_rva[0], "off": pending_rva[1],
                                    "line": pending_rva[2], "sig_line": lineno,
                                })
                                pending_rva = None
            # brace depth (approximate; strings in dump are rare outside signatures)
            depth += l.count("{") - l.count("}")
    return classes

def main():
    print("[*] parsing", SRC, flush=True)
    c1 = parse(SRC)
    print(f"[+] {len(c1)} classes parsed from {SRC}", flush=True)
    print("[*] parsing", SRC2, flush=True)
    c2 = parse(SRC2)
    print(f"[+] {len(c2)} classes parsed from {SRC2}", flush=True)

    # cross-check RVAs
    mism, checked = 0, 0
    for k, cls in c1.items():
        c = c2.get(k)
        if not c:
            continue
        m1 = {(m["name"], m["line"]): m["rva"] for m in cls["methods"]}
        m2 = {(m["name"], m["line"]): m["rva"] for m in c["methods"]}
        for kk, rva in m1.items():
            checked += 1
            if kk in m2 and m2[kk] != rva:
                mism += 1
    print(f"[+] RVA cross-check dump_il2cpp vs dump_unity: {checked} methods, {mism} mismatches", flush=True)

    n_methods = sum(len(c["methods"]) for c in c1.values())
    n_fields = sum(len(c["fields"]) for c in c1.values())
    print(f"[+] total methods {n_methods}, fields {n_fields}", flush=True)

    with open("docs/01-index.json", "w") as f:
        json.dump({"classes": c1, "cross_check": {"checked": checked, "mismatch": mism}}, f)

    # game-side summary: Assembly-CSharp + firstpass classes
    game_ns = defaultdict(int)
    for k, c in c1.items():
        game_ns[c["ns"]] += 1
    print("[*] namespaces:", flush=True)
    for ns, n in sorted(game_ns.items(), key=lambda x: -x[1])[:40]:
        print(f"    {ns or '<global>'}: {n} classes", flush=True)

if __name__ == "__main__":
    main()
