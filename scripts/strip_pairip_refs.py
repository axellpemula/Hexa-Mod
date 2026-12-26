#!/usr/bin/env python3
"""FASE 2 — strip sisa referensi com/pairip di smali game (jaga-jaga; ekspektasi 0).
Menghapus baris invoke yang menyentuh Lcom/pairip + move-result pengekor + const-string
yang memuat 'com.pairip'. Mencatat setiap penghapusan ke stdout (verify.log)."""
import sys, os, re

root = sys.argv[1]
changed = 0
files_changed = []
for dirpath, _, files in os.walk(root):
    for fn in files:
        if not fn.endswith(".smali"):
            continue
        p = os.path.join(dirpath, fn)
        if f"{os.sep}com{os.sep}pairip" in p:
            continue
        with open(p, encoding="utf-8", errors="replace") as f:
            lines = f.readlines()
        out = []
        removed = []
        i = 0
        while i < len(lines):
            ln = lines[i]
            if "Lcom/pairip" in ln:
                removed.append((i + 1, ln.strip()[:120]))
                if re.match(r"\s*invoke-", ln):
                    j = i + 1
                    while j < len(lines) and (lines[j].strip() == "" or lines[j].strip().startswith(".line")):
                        j += 1
                    if j < len(lines) and re.match(r"\s*move-result", lines[j]):
                        removed.append((j + 1, lines[j].strip()[:120]))
                        i = j  # loop luar akan i+=1 → lompat ke selanjutnya setelah move-result
                i += 1
                continue
            if re.match(r"\s*const-string", ln) and re.search(r'"[^"]*com[./]pairip[^"]*"', ln):
                removed.append((i + 1, ln.strip()[:120]))
                i += 1
                continue
            out.append(ln)
            i += 1
        if removed:
            with open(p, "w", encoding="utf-8") as f:
                f.writelines(out)
            changed += len(removed)
            files_changed.append((os.path.relpath(p, root), len(removed)))
            print(f"[strip] {os.path.relpath(p, root)}: {len(removed)} baris dihapus")
            for lno, txt in removed[:6]:
                print(f"[strip]   L{lno}: {txt}")

print(f"[strip] TOTAL: {changed} baris di {len(files_changed)} file")
if files_changed:
    print("[strip] PERHATIAN: masih ada referensi pairip di smali game — cek daftar di atas")
