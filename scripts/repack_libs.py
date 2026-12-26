#!/usr/bin/env python3
"""FASE 3 — siapkan ZIP untuk zipalign: lib/*.so dan resources.arsc harus STORED
(extractNativeLibs=false, targetSdk 37). Entri lain dipertahankan apa adanya."""
import sys, zipfile

src, dst = sys.argv[1], sys.argv[2]
zin = zipfile.ZipFile(src, "r")
zout = zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED)
n_stored = 0
for info in zin.infolist():
    data = zin.read(info.filename)
    comp = info.compress_type
    if (info.filename.startswith("lib/") and info.filename.endswith(".so")) or info.filename == "resources.arsc":
        if comp != zipfile.ZIP_STORED:
            comp = zipfile.ZIP_STORED
            n_stored += 1
    zi = zipfile.ZipInfo(info.filename, date_time=info.date_time)
    zi.compress_type = comp
    zi.external_attr = info.external_attr
    zi.internal_attr = info.internal_attr
    zi.create_system = info.create_system
    zout.writestr(zi, data)
zout.close()
zin.close()
print(f"[repack] entri .so/arsc yang di-STORED ulang: {n_stored}")
