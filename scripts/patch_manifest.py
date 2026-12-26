#!/usr/bin/env python3
"""FASE 2 — patch AndroidManifest.xml hasil decode apktool:
1. android:name application: com.pairip.application.Application -> com.android.support.HexaApp
2. hapus <activity com.pairip.licensecheck.LicenseActivity>
3. hapus uses-permission com.android.vending.CHECK_LICENSE (pairip)
4. tambah SYSTEM_ALERT_WINDOW (mod overlay) bila belum ada
5. tambah activity com.android.support.MainActivity (launcher kedua, label Hexa Mods)
   + service com.android.support.Launcher
6. assert: tidak ada 'com.pairip' tersisa
"""
import sys, re, traceback

path = sys.argv[1]
try:
    # STRICT: manifest decode apktool wajib teks. Baca errors="strict" — bila ternyata
    # biner (mis. apktool -r menyalin manifest mentah), gagal KERAS, jangan mangling.
    xml = open(path, encoding="utf-8", errors="strict").read()
except UnicodeDecodeError as e:
    print(f"[manifest] FATAL: {path} BUKAN TEKS UTF-8 (kemungkinan binary AXML): {e}")
    print("[manifest] decode apktool harus FULL (tanpa -r) agar manifest berupa teks")
    sys.exit(1)
except OSError as e:
    print(f"[manifest] GAGAL baca {path}: {e}")
    traceback.print_exc()
    sys.exit(1)
if not xml.lstrip().startswith("<?xml"):
    print("[manifest] FATAL: file tidak diawali <?xml — bukan manifest teks hasil decode")
    sys.exit(1)

# 1. application android:name -> HexaApp
new_xml, n1 = re.subn(
    r'(<application\b[^>]*?android:name=")com\.pairip[^"]*(")',
    r"\1com.android.support.HexaApp\2",
    xml, flags=re.S)
if n1 == 0:
    if re.search(r"<application\b[^>]*?android:name=", xml, flags=re.S):
        print("[manifest] PERINGATAN: application punya android:name tapi bukan com.pairip — tidak diubah")
    else:
        new_xml, n1 = re.subn(r"(<application\b)",
                              r'\1\n        android:name="com.android.support.HexaApp"',
                              xml, count=1, flags=re.S)
        print(f"[manifest] android:name disisipkan ke <application> ({n1})")
print(f"[manifest] application android:name -> HexaApp (replace={n1})")
xml = new_xml

# 2. hapus activity pairip
xml, n2 = re.subn(r"[ \t]*<activity\b[^>]*?com\.pairip[^>]*?/>\s*\n", "", xml)
xml, n2b = re.subn(r"[ \t]*<activity\b[^>]*?com\.pairip[^>]*?>\s*</activity>\s*\n", "", xml)
print(f"[manifest] pairip activity dihapus (selfclosing={n2}, block={n2b})")

# 3. hapus permission CHECK_LICENSE
xml, n3 = re.subn(r'[ \t]*<uses-permission\b[^>]*?com\.android\.vending\.CHECK_LICENSE[^>]*?/>\s*\n', "", xml)
print(f"[manifest] CHECK_LICENSE permission dihapus ({n3})")

# 4. tambah SYSTEM_ALERT_WINDOW bila belum ada
if "android.permission.SYSTEM_ALERT_WINDOW" not in xml:
    xml, n4 = re.subn(r"(<application\b)",
                      r'    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />\n\1',
                      xml, count=1)
    print(f"[manifest] SYSTEM_ALERT_WINDOW ditambahkan ({n4})")
else:
    print("[manifest] SYSTEM_ALERT_WINDOW sudah ada")

# 5. mod activity + service sebelum </application>
mod_components = """    <activity
        android:exported="true"
        android:label="Hexa Mods"
        android:name="com.android.support.MainActivity">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
    <service
        android:exported="false"
        android:name="com.android.support.Launcher"
        android:stopWithTask="true" />
"""
if "com.android.support.MainActivity" not in xml:
    xml, n5 = re.subn(r"(</application>)", mod_components + r"\1", xml, count=1)
    print(f"[manifest] MainActivity + service Launcher ditambahkan ({n5})")
else:
    print("[manifest] komponen mod sudah ada")

# 6. assert bersih
residual = re.findall(r"com\.pairip", xml)
print(f"[manifest] sisa 'com.pairip' di manifest: {len(residual)}")
if residual:
    print("[manifest] GAGAL: masih ada referensi pairip")
    sys.exit(1)

# validasi well-formed sebelum ditulis (fail-fast sebelum build mahal)
import xml.etree.ElementTree as ET
try:
    root = ET.fromstring(xml)
    n_app = len(root.findall("application"))
    print(f"[manifest] validasi XML OK (root={root.tag}, <application>={n_app})")
except ET.ParseError as e:
    print(f"[manifest] GAGAL: hasil patch bukan XML well-formed: {e}")
    sys.exit(1)

try:
    open(path, "w", encoding="utf-8").write(xml)
except OSError as e:
    print(f"[manifest] GAGAL tulis {path}: {e}")
    traceback.print_exc()
    sys.exit(1)
print("[manifest] OK — manifest dipatch")
