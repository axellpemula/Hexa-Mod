#!/usr/bin/env bash
# Hexa Mods — FASE 2+3: bypass PairIP (Strategi B: buang total) + injeksi mod + build + gate statis.
# Input:  work/*.apk   = base APK ori (read-only, hanya dibaca; salinan kerja di work/harden)
#         dist/*.apk   = hexamods-standalone (mod dex + libhexamods.so)
#         LAUNCHER_ACTIVITY (env) = activity launcher game hasil triage
# Output: dist/hexamods-test.apk, work/harden/verify.log, work/harden/manifest-final.xml
set -uo pipefail
cd "$(dirname "$0")/.."

BASE_APK=$(ls work/*.apk 2>/dev/null | head -1)
MOD_APK=$(ls dist/*release*.apk 2>/dev/null | head -1)
[ -z "$MOD_APK" ] && MOD_APK=$(ls dist/*.apk 2>/dev/null | head -1)
if [ -z "${BASE_APK:-}" ] || [ -z "${MOD_APK:-}" ]; then echo "ERROR: base/mod APK tidak ketemu"; exit 1; fi

T=work/harden
rm -rf "$T"; mkdir -p "$T" dist
V="$T/verify.log"
APKTOOL_JAR="$T/apktool.jar"
curl -sSL -o "$APKTOOL_JAR" https://github.com/iBotPeaches/Apktool/releases/download/v2.9.3/apktool_2.9.3.jar
BT=$(ls -d "${ANDROID_HOME:-/usr/local/lib/android/sdk}"/build-tools/*/ | sort -V | tail -1)
LAUNCHER="${LAUNCHER_ACTIVITY:-com.unity3d.player.UnityPlayerActivity}"

log() { echo "$@" | tee -a "$V"; }

# annotation GH (terbaca via check-runs API walau log run diblokir)
ann() {
  local msg
  msg=$(printf '%s' "$3" | tr '\n\r\t' '   ' | sed 's/%/%25/g')
  echo "::$1 title=$2::${msg:0:3500}"
}

die() { log "$@"; ann error "harden_fail" "=== verify.log tail === $(tail -c 2800 "$V")"; exit 1; }


log "=== HEXA MODS HARDEN — $(date -u '+%FT%TZ') ==="
log "BASE_APK=$BASE_APK"
sha256sum "$BASE_APK" >> "$V"
log "MOD_APK=$MOD_APK"
sha256sum "$MOD_APK" >> "$V"
log "LAUNCHER_ACTIVITY=$LAUNCHER"
log ""

# ---- rollback artifact: salinan base ori (belum dipatch) ----
cp "$BASE_APK" dist/rollback-1-base-original.apk

# ---- [P0] decode base FULL (smali + manifest TEKS + res; lib/.so tetap mentah) ----
log "== [P0] apktool decode (FULL — manifest harus teks) =="
java -Xmx3g -jar "$APKTOOL_JAR" d -f -o "$T/base" "$BASE_APK" > "$T/decode.log" 2>&1 \
  || { log "GAGAL decode"; tail -20 "$T/decode.log" >> "$V"; die "decode base gagal — cek tail"; }
log "decode OK: $(ls -d "$T"/base/smali* | tr '\n' ' ')"
head -c 5 "$T/base/AndroidManifest.xml" | grep -q "<?xml" \
  || die "AndroidManifest.xml hasil decode BUKAN teks — decode tidak lengkap"

# ---- [P1] buang class com/pairip (Strategi B) ----
log ""
log "== [P1] hapus smali com/pairip =="
N_PAIRIP=$(find "$T/base" -path "*/com/pairip/*" -name "*.smali" | wc -l)
log "file smali com/pairip ditemukan: $N_PAIRIP"
find "$T/base" -path "*/com/pairip*" -type d -exec rm -rf {} + 2>/dev/null || true
find "$T/base" -path "*/com/pairip*" -type f -delete 2>/dev/null || true
log "tersisa setelah hapus: $(find "$T/base" -path "*/com/pairip*" | wc -l)"

# strip sisa referensi (ekspektasi 0 — dipangkas tetap sebagai jaga-jaga)
log ""
log "== [P1b] strip referensi pairip di smali game =="
python3 scripts/strip_pairip_refs.py "$T/base" >> "$V" 2>&1

# ---- [P2] HexaApp smali (host injeksi loadLibrary, subclass Application) ----
log ""
log "== [P2] injeksi HexaApp (loadLibrary hexamods di attachBaseContext) =="
SM5="$T/base/smali_classes5"
mkdir -p "$SM5/com/android/support"
cp scripts/HexaApp.smali "$SM5/com/android/support/HexaApp.smali"
log "smali ditambahkan: smali_classes5/com/android/support/HexaApp.smali"
log "hex asli: <tidak ada — kelas baru>; hex pengganti: smali baru (lihat scripts/HexaApp.smali)"
log "alasan: game tidak punya custom Application (satu-satunya subclass Application = pairip);"
log "        HexaApp = subclass android.app.Application yang memanggil loadLibrary + auto-start service"

# ---- [P3] merge dex mod (apktool decode mod APK -> salin smali ke smali_classes5) ----
log ""
log "== [P3] merge dex mod =="
java -Xmx3g -jar "$APKTOOL_JAR" d -f -o "$T/mod-decode" "$MOD_APK" > "$T/mod-decode.log" 2>&1 \
  || { log "GAGAL decode mod APK"; tail -20 "$T/mod-decode.log" >> "$V"; die "decode mod gagal"; }
cp -r "$T/mod-decode/smali/." "$SM5/"
log "class mod dimerged ke smali_classes5:"
(cd "$T/mod-decode/smali" && find . -name "*.smali" | head -30) >> "$V"

# patch launcher game di MainActivity mod
N_PATCH=$(grep -c 'com.unity3d.player.UnityPlayerActivity' "$SM5/com/android/support/MainActivity.smali" || true)
log ""
log "== [P3b] patch MainActivity.GameActivity const-string =="
log "hex asli: const-string 'com.unity3d.player.UnityPlayerActivity' ($N_PATCH baris)"
sed -i "s|com.unity3d.player.UnityPlayerActivity|$LAUNCHER|g" "$SM5/com/android/support/MainActivity.smali"
log "hex pengganti: const-string '$LAUNCHER'"
log "alasan: launcher game EC2 = EpicConquestPlayerActivity (hasil triage manifest), bukan UnityPlayerActivity"

# ---- [P4] manifest ----
log ""
log "== [P4] patch AndroidManifest =="
python3 scripts/patch_manifest.py "$T/base/AndroidManifest.xml" >> "$V" 2>&1 \
  || die "patch manifest gagal"
cp "$T/base/AndroidManifest.xml" "$T/manifest-patched.xml"
log "patch manifest: android:name->HexaApp; hapus LicenseActivity; hapus CHECK_LICENSE;"
log "               +SYSTEM_ALERT_WINDOW; +MainActivity(launcher, label Hexa Mods); +service Launcher"

# ---- [P5] libs: buang pairip (verifikasi), sisipkan libhexamods ----
log ""
log "== [P5] lib arm64-v8a =="
N_PCORE=$(find "$T/base/lib" -name "libpairipcore.so" 2>/dev/null | wc -l)
log "libpairipcore.so di base: $N_PCORE (triage: 0 — dex-only)"
find "$T/base/lib" -name "libpairipcore.so" -delete 2>/dev/null || true
mkdir -p "$T/base/lib/arm64-v8a"
unzip -j -o "$MOD_APK" "lib/arm64-v8a/libhexamods.so" -d "$T/mod-lib" > /dev/null
cp "$T/mod-lib/libhexamods.so" "$T/base/lib/arm64-v8a/"
sha256sum "$T/base/lib/arm64-v8a/libhexamods.so" >> "$V"
log "libhexamods.so disisipkan di lib/arm64-v8a/"

# ---- [P6] rebuild ----
log ""
log "== [P6] apktool build =="
java -Xmx3g -jar "$APKTOOL_JAR" b -f --use-aapt1 -o "$T/base-unsigned.apk" "$T/base" > "$T/build.log" 2>&1 \
  || { log "GAGAL apktool build"; tail -30 "$T/build.log" >> "$V"; die "apktool build gagal"; }
log "build OK: $(ls -la "$T/base-unsigned.apk" | awk '{print $5}') bytes"

# bisect manifest: badging pada tiap tahap pipeline (pinpoint korupsi bila ada)
BIS() { "${BT}aapt2" dump badging "$1" >/dev/null 2>>"$V" && log "bisect badging $2 = OK" || log "bisect badging $2 = GAGAL"; }
BIS "$T/base-unsigned.apk" "base-unsigned"
# ---- [P7] STORED libs + arsc, zipalign, sign ----
log ""
log "== [P7] repack stored-libs + zipalign + apksigner =="
python3 scripts/repack_libs.py "$T/base-unsigned.apk" "$T/base-stored.apk" >> "$V"
BIS "$T/base-stored.apk" "base-stored"
"${BT}zipalign" -f -p 4 "$T/base-stored.apk" "$T/base-aligned.apk" >> "$V" 2>&1 \
  || die "zipalign gagal"
BIS "$T/base-aligned.apk" "base-aligned"
keytool -genkeypair -v -keystore "$T/hexa.jks" -alias hexa \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass hexamods123 -keypass hexamods123 \
  -dname "CN=Hexa Mods, OU=Hexa, O=Hexa, L=Indramayu, ST=Jawa Barat, C=ID" > /dev/null 2>&1
"${BT}apksigner" sign --ks "$T/hexa.jks" --ks-pass pass:hexamods123 \
  --key-pass pass:hexamods123 --out dist/hexamods-test.apk "$T/base-aligned.apk" >> "$V" 2>&1 \
  || die "apksigner sign gagal"
"${BT}apksigner" verify --print-certs dist/hexamods-test.apk >> "$V" 2>&1 \
  || die "apksigner verify (pasca-sign) gagal"
log "signed: dist/hexamods-test.apk"

# ================= GATE STATIS (7 cek) =================
log ""
log "=== GATE STATIS (7 cek wajib) ==="
FAIL=0

# G1: tidak ada entri file *pairip* di APK
N1=$(unzip -l dist/hexamods-test.apk | grep -ci pairip || true)
log "G1 unzip|grep pairip = $N1 (wajib 0)"
[ "$N1" -eq 0 ] || FAIL=1

# G2: baksmali final APK + rg com/pairip = kosong
rm -rf "$T/final-decode"
java -Xmx3g -jar "$APKTOOL_JAR" d -f -r -o "$T/final-decode" dist/hexamods-test.apk > /dev/null 2>&1 \
  || { log "G2 decode final gagal"; FAIL=1; }
N2=$(grep -rE "com[./]pairip" --include="*.smali" "$T/final-decode" 2>/dev/null | wc -l)
log "G2 smali final com/pairip = $N2 (wajib 0)"
[ "$N2" -eq 0 ] || FAIL=1

# bukti manifest final: aapt2/aapt dump xmltree; fallback = manifest teks hasil decode G2
MFDUMP=0
"$BT/aapt2" dump xmltree dist/hexamods-test.apk --file AndroidManifest.xml > "$T/manifest-final.xml" 2>>"$V" && MFDUMP=1 \
  || "$BT/aapt2" dump xmltree --file AndroidManifest.xml dist/hexamods-test.apk > "$T/manifest-final.xml" 2>>"$V" && MFDUMP=1 \
  || "${BT}aapt" dump xmltree dist/hexamods-test.apk AndroidManifest.xml > "$T/manifest-final.xml" 2>>"$V" && MFDUMP=1 \
  || true
if [ ! -s "$T/manifest-final.xml" ] && [ -f "$T/final-decode/AndroidManifest.xml" ]; then
  cp "$T/final-decode/AndroidManifest.xml" "$T/manifest-final.xml"
  log "(aapt dump xmltree gagal — manifest-final.xml dari decode apktool, teks)"
fi
log "manifest-final.xml: $(wc -c < "$T/manifest-final.xml" 2>/dev/null) bytes (dump-aapt=$MFDUMP)"

# G3: manifest final bebas pairip
N3=$(grep -c "com.pairip" "$T/manifest-final.xml" || true)
log "G3 manifest final com.pairip = $N3 (wajib 0)"
[ "$N3" -eq 0 ] || FAIL=1

# G3b (proxy instalabilitas): manifest final HARUS parseable parser keluarga ART (aapt + aapt2)
if "${BT}aapt2" dump badging dist/hexamods-test.apk > "$T/badging-aapt2.txt" 2>>"$V"; then
  log "G3b aapt2 dump badging = LULUS ($(head -1 "$T/badging-aapt2.txt" | cut -c1-100))"
else
  log "G3b aapt2 dump badging = GAGAL — manifest mungkin korup"; FAIL=1
fi
if "${BT}aapt" dump badging dist/hexamods-test.apk > "$T/badging-aapt.txt" 2>>"$V"; then
  log "G3b aapt dump badging = LULUS ($(head -1 "$T/badging-aapt.txt" | cut -c1-100))"
else
  log "G3b aapt dump badging = GAGAL — manifest mungkin korup"; FAIL=1
fi
# baseline: aapt2 pada manifest BASE ori (referensi parser thd APK Play)
"${BT}aapt2" dump badging "$BASE_APK" > "$T/badging-base.txt" 2>>"$V" \
  && log "baseline aapt2 badging BASE ori = LULUS" \
  || log "baseline aapt2 badging BASE ori = GAGAL (informasi)"

# G4: libhexamods.so di lib/arm64-v8a
N4=$(unzip -l dist/hexamods-test.apk | grep -c "lib/arm64-v8a/libhexamods.so" || true)
log "G4 libhexamods.so di lib/arm64-v8a = $N4 (wajib 1)"
[ "$N4" -ge 1 ] || FAIL=1

# G5: libil2cpp.so ada + catat hash (Strategi B: native TIDAK dipatch → hash SAMA by design)
unzip -j -o dist/hexamods-test.apk "lib/arm64-v8a/libil2cpp.so" -d "$T/final-lib" > /dev/null 2>&1
unzip -j -o "$BASE_APK" "lib/arm64-v8a/libil2cpp.so" -d "$T/orig-lib" > /dev/null 2>&1
H1=$(sha256sum "$T/final-lib/libil2cpp.so" 2>/dev/null | awk '{print $1}')
H2=$(sha256sum "$T/orig-lib/libil2cpp.so" 2>/dev/null | awk '{print $1}')
if [ -z "$H1" ]; then log "G5 libil2cpp.so TIDAK ADA (gagal)"; FAIL=1
else
  log "G5 libil2cpp.so ada; sha256 final=$H1"
  log "   sha256 ori  =$H2"
  if [ "$H1" = "$H2" ]; then
    log "   status: SAMA — BENAR untuk Strategi B (native game tidak dipatch; deviasi terdokumentasi)"
  else
    log "   status: BEDA dari ori — periksa (tidak diharapkan di Strategi B)"
  fi
fi

# G6: zipalign -c -p 4
if "${BT}zipalign" -c -p 4 dist/hexamods-test.apk >> "$V" 2>&1; then
  log "G6 zipalign -c -p 4 = LULUS"
else
  log "G6 zipalign -c -p 4 = GAGAL"; FAIL=1
fi

# G7: apksigner verify
if "${BT}apksigner" verify dist/hexamods-test.apk >> "$V" 2>&1; then
  log "G7 apksigner verify = LULUS"
else
  log "G7 apksigner verify = GAGAL"; FAIL=1
fi

# hasil komponen mod di manifest final (bukti tambahan)
log ""
log "Komponen mod di manifest final:"
grep -E "HexaApp|com.android.support" "$T/manifest-final.xml" | head -12 >> "$V" 2>/dev/null || true

log ""
if [ "$FAIL" -eq 0 ]; then
  log "=== GATE STATIS: 7/7 LULUS ==="
  ann notice "harden_pass" "GATE STATIS 7/7 LULUS. Ringkasan: $(tail -c 1800 "$V")"
else
  log "=== GATE STATIS: GAGAL — job di-fail ==="
  die "gate statis gagal (FAIL=1)"
fi

# tulang punggung bukti: salin verify.log ke job summary (terlihat di UI run)
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  cat "$V" >> "$GITHUB_STEP_SUMMARY" 2>/dev/null || true
fi
