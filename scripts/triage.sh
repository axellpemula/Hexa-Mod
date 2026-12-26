#!/usr/bin/env bash
# Hexa Mods — FASE 0: PairIP triage (GATE 0). Dijalankan di CI (sandbox tidak bisa unduh base APK).
# Output: docs/11-pairip-map.md (commit [skip ci]) + docs/triage/* (bukti kecil) + artifact mentah.
set -uo pipefail
cd "$(dirname "$0")/.."

BASE_APK=$(ls work/*.apk 2>/dev/null | head -1)
if [ -z "${BASE_APK}" ]; then echo "ERROR: tidak ada APK di work/"; exit 1; fi
echo "BASE_APK=$BASE_APK"

mkdir -p work/triage docs/triage
T=work/triage
APKTOOL_JAR="$T/apktool.jar"
BAKSMALI_JAR="$T/baksmali.jar"

curl -sSL -o "$APKTOOL_JAR" https://github.com/iBotPeaches/Apktool/releases/download/v2.9.3/apktool_2.9.3.jar
curl -sSL -o "$BAKSMALI_JAR" https://repo1.maven.org/maven2/org/smali/baksmali/2.5.2/baksmali-2.5.2.jar
ls -la "$APKTOOL_JAR" "$BAKSMALI_JAR"

AAPT2=$(ls -d "${ANDROID_HOME:-/usr/local/lib/android/sdk}"/build-tools/*/aapt2 2>/dev/null | sort -V | tail -1)
echo "AAPT2=$AAPT2"
AAPT2="${AAPT2:-aapt2}"

{
echo "# 11 — PAIRIP MAP (GATE 0)"
echo ""
echo "Dibuat otomatis oleh CI (job triage) $(date -u '+%Y-%m-%dT%H:%M:%SZ')."
echo ""
echo "## 0. Base APK"
echo ""
echo '```'
sha256sum "$BASE_APK"
unzip -l "$BASE_APK" | tail -1
echo '```'
echo ""
echo "## 1. Native pairip"
echo ""
echo '```'
(unzip -l "$BASE_APK" | grep -i pairip) || echo "(tidak ada entri *pairip* di APK)"
echo '```'
rm -rf "$T/native"; mkdir -p "$T/native"
(unzip -o -q "$BASE_APK" 'lib/*pairip*' -d "$T/native") || true
echo ""
echo "SHA-256 native pairip yang diekstrak:"
echo ""
echo '```'
(find "$T/native" -type f -name "*pairip*" -exec sha256sum {} \; -exec ls -la {} \;) || echo "(tidak ada lib pairip)"
echo '```'
echo ""
echo "## 2. Dekode smali semua dex (apktool d -r = smali, resource mentah)"
echo ""
rm -rf "$T/decode"
java -jar "$APKTOOL_JAR" d -f -r -o "$T/decode" "$BASE_APK" > "$T/apktool-decode.log" 2>&1
RC=$?
if [ $RC -ne 0 ]; then
  echo "APKTOOL DECODE GAGAL (RC=$RC):"; echo '```'; tail -20 "$T/apktool-decode.log"; echo '```'; exit 1
fi
echo "Direktori smali:"
echo ""
echo '```'
ls -d "$T"/decode/smali* | sed "s|$T/decode/||"
echo '```'
echo "Daftar dex:"
echo ""
echo '```'
(unzip -l "$BASE_APK" | grep -E "classes[0-9]*\.dex") || true
echo '```'
echo ""
find "$T/decode" -path "*/com/pairip/*" -name "*.smali" | sort > "$T/pairip-classes.txt"
N_CLASSES=$(wc -l < "$T/pairip-classes.txt")
echo "Jumlah file smali com/pairip: **$N_CLASSES** — daftar (relatif dari decode root):"
echo ""
echo '```'
sed "s|$T/decode/||" "$T/pairip-classes.txt" | head -100
echo '```'
echo ""
echo "### Kandidat Application class asli (kelas dengan .super Landroid/app/Application;)"
echo ""
grep -rl "\.super Landroid/app/Application;" --include="*.smali" "$T/decode" | sort > "$T/app-subclasses.txt"
echo '```'
sed "s|$T/decode/||" "$T/app-subclasses.txt" | head -40
echo '```'
echo ""
echo "### Referensi string license/integrity di smali non-pairip"
echo ""
grep -rn "CHECK_LICENSE\|licensecheck\|SignatureCheck\|LicenseClient\|verifyIntegrity" --include="*.smali" "$T/decode" | grep -v "/com/pairip/" > "$T/license-refs.txt" || true
echo '```'
sed "s|$T/decode/||" "$T/license-refs.txt" | head -30
echo '```'
echo ""
} > docs/11-pairip-map.md

# potongan smali kelas pairip (bukti per kelas)
mkdir -p "$T/pairip-smali" docs/triage/pairip-smali
while IFS= read -r f; do
  base=$(echo "$f" | sed "s|$T/decode/||; s|/|__|g")
  cp "$f" "$T/pairip-smali/$base" 2>/dev/null || true
done < "$T/pairip-classes.txt"
cp "$T"/pairip-smali/* docs/triage/pairip-smali/ 2>/dev/null || true

{
echo "### Isi kelas kunci com/pairip (potongan)"
echo ""
for key in application__Application licensecheck SignatureCheck VMRunner LicenseClient; do
  f=$(ls "$T"/pairip-smali/*"$key"*.smali 2>/dev/null | head -1)
  if [ -n "$f" ]; then
    echo "#### $key"
    echo ""
    echo '```smali'
    grep -E "^\.method|^\.class|^\.super|invoke-static|invoke-virtual|const-string|loadLibrary|return" "$f" | head -60
    echo '```'
    echo ""
  fi
done
echo "## 3. Manifest (aapt2 dump xmltree)"
echo ""
"$AAPT2" dump xmltree --file AndroidManifest.xml "$BASE_APK" > "$T/manifest-dump.txt" 2>"$T/manifest-dump.err" || \
  "$AAPT2" dump xmltree "$BASE_APK" AndroidManifest.xml > "$T/manifest-dump.txt" 2>>"$T/manifest-dump.err" || true
python3 scripts/parse_manifest.py "$T/manifest-dump.txt" | tee "$T/parsed-stdout.txt"
echo ""
echo "Ringkasan manifest (parsed.env):"
echo ""
echo '```'
cat "$T/parsed.env"
echo '```'
echo ""
echo "## 4. Titik panggil com/pairip (call sites di smali non-pairip)"
echo ""
grep -rn "Lcom/pairip" --include="*.smali" "$T/decode" | grep -v "/com/pairip/" > "$T/pairip-callsites.txt" || true
NC=$(wc -l < "$T/pairip-callsites.txt")
echo "Jumlah call site: **$NC** — daftar:"
echo ""
echo '```'
head -80 "$T/pairip-callsites.txt" | sed "s|$T/decode/||"
echo '```'
echo ""
echo "Pola per instruksi (distribusi):"
echo ""
echo '```'
grep -oE "invoke-[a-z/-]+ [^,]+, Lcom/pairip/[^\s]*->[^\s]+\([^)]*\)[^\s]*" "$T/pairip-callsites.txt" | sort | uniq -c | sort -rn | head -20 || true
echo '```'
echo ""
echo "## 4b. loadLibrary pairipcore"
echo ""
grep -rn "pairipcore" --include="*.smali" "$T/decode" > "$T/loadlibrary-pairip.txt" || true
echo '```'
head -30 "$T/loadlibrary-pairip.txt" | sed "s|$T/decode/||"
echo '```'
echo ""
echo "## 5. Jejak integritas"
echo ""
PCORE=$(find "$T/native" -name "libpairipcore.so" | head -1)
if [ -n "$PCORE" ]; then
  echo "strings pada libpairipcore.so (filter):"
  echo ""
  echo '```'
  (strings "$PCORE" 2>/dev/null || grep -aoE "[ -~]{6,}" "$PCORE") | grep -iE "signature|license|integrity|verify|cert|sha|classes\.dex|\.apk|exit|check" | head -40
  echo '```'
else
  echo "(libpairipcore.so tidak ada — filter strings dilewati)"
fi
echo ""
echo "const-string di kelas pairip (kandidat hash/config):"
echo ""
echo '```'
grep -rhn "const-string" "$T/pairip-smali" 2>/dev/null | head -40
echo '```'
echo ""
echo "## 6. Titik injeksi mod (rencana; base APK = APK ori tanpa mod)"
echo ""
echo "- Base APK belum memuat mod (bukti: \`unzip -l | grep -i hexamods\` di bawah)."
echo '```'
(unzip -l "$BASE_APK" | grep -i hexamods) || echo "(tidak ada libhexamods.so — sesuai ekspektasi, base ori)"
echo '```'
echo "- Injeksi direncanakan: (a) launcher \`com.android.support.MainActivity\` (dex mod) yang meluncurkan"
echo "  activity launcher game (\$LAUNCHER_ACTIVITY) dan men-start service overlay \`com.android.support.Launcher\`;"
echo "  (b) \`System.loadLibrary(\"hexamods\")\` di Application asli (attachBaseContext) bila kelasnya tersedia —"
echo "  dua-duanya **tidak bergantung** pada \`com.pairip.*\` (aturan keras 5)."
echo ""
echo "## Gate 0"
echo ""
echo "- [x] poin 1 native — di atas"
echo "- [x] poin 2 dex class — di atas"
echo "- [x] poin 3 manifest — di atas"
echo "- [x] poin 4 call sites — di atas"
echo "- [x] poin 5 jejak integritas — di atas"
echo "- [x] poin 6 titik injeksi — di atas"
echo "- [x] baseline gejala: docs/10-baseline.md"
} >> docs/11-pairip-map.md

# bukti kecil untuk commit
cp "$T/manifest-dump.txt" docs/triage/manifest-dump.txt 2>/dev/null || true
cp "$T/pairip-classes.txt" docs/triage/pairip-classes.txt 2>/dev/null || true
cp "$T/pairip-callsites.txt" docs/triage/pairip-callsites.txt 2>/dev/null || true
cp "$T/app-subclasses.txt" docs/triage/app-subclasses.txt 2>/dev/null || true
cp "$T/license-refs.txt" docs/triage/license-refs.txt 2>/dev/null || true
cp "$T/loadlibrary-pairip.txt" docs/triage/loadlibrary-pairip.txt 2>/dev/null || true
cp "$T/parsed.env" docs/triage/parsed.env 2>/dev/null || true
cp "$T/native-strings.txt" docs/triage/native-strings.txt 2>/dev/null || true

# raw evidence untuk artifact (exclude decode tree besar)
rm -f "$T/native-strings.txt"
PCORE=$(find "$T/native" -name "libpairipcore.so" | head -1)
if [ -n "$PCORE" ]; then
  (strings "$PCORE" 2>/dev/null || grep -aoE "[ -~]{6,}" "$PCORE") | grep -iE "signature|license|integrity|verify|cert|sha|classes\.dex|\.apk|exit|check" | head -60 > "$T/native-strings.txt" || true
fi
cp "$T/native-strings.txt" docs/triage/native-strings.txt 2>/dev/null || true

echo "TRIAGE DONE"
