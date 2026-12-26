# 12 — STRATEGI PAIRIP (GATE 1)

## GATE 0 — hasil triage (bukti: docs/11-pairip-map.md + docs/triage/*)

| Poin | Bukti |
|---|---|
| 1 Native | **TIDAK ADA** `*pairip*` di APK (`unzip -l | grep -i pairip` = kosong) — tanpa `libpairipcore.so`, tanpa VM native |
| 2 Dex | 48 file smali `com/pairip/**`: `application/Application.smali` + `licensecheck/{LicenseClient(+26 lambda), LicenseActivity, ILicenseV2ResultListener, LicenseContentProvider, LicenseResponseHelper, RepeatedCheckMetadata, TrialClient, TrialStatus, LicenseCheckException, LicenseClient-IA}` (docs/triage/pairip-classes.txt) |
| 3 Manifest | `<application android:name="com.pairip.application.Application">`; `<activity android:name="com.pairip.licensecheck.LicenseActivity" android:exported="false"/>`; `<uses-permission com.android.vending.CHECK_LICENSE/>`; **tidak ada** meta-data `com.pairip.applicationName` (docs/triage/parsed.env, manifest-dump.txt) |
| 4 Titik panggil | `grep Lcom/pairip` di smali non-pairip = **0 call site** → satu-satunya pintu masuk adalah manifest (instantiation Application saat proses start + LicenseActivity saat cek gagal) |
| 5 Jejak integritas | Tidak ada native lib; integritas = jalur dex license check (Licensing via `CHECK_LICENSE`); bukti tambahan di docs/triage/license-refs.txt (hanya okhttp annotation, tidak relevan) |
| 6 Titik injeksi mod | Base ori = tanpa mod. Injeksi direncanakan: `com.android.support.HexaApp` (Application-level `loadLibrary("hexamods")`), launcher kedua `com.android.support.MainActivity` (flow izin overlay + launch game), service `com.android.support.Launcher` — semuanya **tidak bergantung `com.pairip.*`** |

Fakta pendukung lain: versionName **3.2.3**, package `com.GacoGames.EC2`, minSdk 29 / targetSdk 37,
launcher game `com.gacogames.ec2bridge.EpicConquestPlayerActivity`, **kelas extends Application hanya
pairip** → game tidak punya custom Application asli (original = default framework).

## Keputusan: STRATEGI B — Buang PairIP total (dengan netralisasi ala A sebagai bagian dari B)

Alasan (berbasis bukti di atas, bukan asumsi):
1. **Proteksinya dex-only** (tanpa libpairipcore) — tidak ada VM yang perlu dipertahankan; yang
   tersisa hanyalah license check Play (`CHECK_LICENSE` + `LicenseClient/LicenseActivity`).
2. **APK repack tidak akan pernah lulus license check Play** (bukan install dari Play, signature
   beda) → Strategi A (netralkan hasil cek) menyisakan `com.pairip.*` + `LicenseActivity` +
   `CHECK_LICENSE` di APK dan tetap mengeksekusi kode pairip tiap cold start — risiko sisa
   pemeriksaan periodik (LicenseClient punya DelayedTaskExecutor = re-check berkala, bukti
   nama kelas `LicenseClient$DelayedTaskExecutor`). Kriteria statis GATE 2 (tugas ini) juga
   **mewajibkan** kondisi akhir tanpa pairip.
3. **0 call site** di luar com/pairip → penghapusan class tidak merusak dex game (tidak ada
   referensi yang harus di-strip dari smali game; tetap diverifikasi ulang otomatis).
4. Original Application = tidak ada (default framework) → manifest menunjuk `HexaApp` (subclass
   `android.app.Application` milik mod) sebagai host injeksi `loadLibrary`; perilaku default
   dipertahankan.

## Daftar file yang disentuh (semua di salinan work/, base APK ori read-only)

| # | Aksi | File |
|---|---|---|
| 1 | Hapus tree | `smali/com/pairip/**` (48 file, semua dex diperiksa) |
| 2 | Strip sisa referensi (jaga-jaga; ekspektasi 0) | smali apa pun yang menyebut `Lcom/pairip` / const-string `com.pairip` |
| 3 | Tambah smali | `smali_classes5/com/android/support/HexaApp.smali` (baru, milik mod) |
| 4 | Merge dex mod | `smali_classes5/**` ← apktool decode (mod APK): `com.android.support.{MainActivity,Launcher,Menu,Preferences,Main,CrashHandler}` |
| 5 | Patch smali mod | `MainActivity.smali`: const-string `com.unity3d.player.UnityPlayerActivity` → `com.gacogames.ec2bridge.EpicConquestPlayerActivity` |
| 6 | Manifest | `android:name` → `com.android.support.HexaApp`; hapus activity pairip; hapus `CHECK_LICENSE`; tambah `SYSTEM_ALERT_WINDOW`, `<activity com.android.support.MainActivity>` (launcher kedua, label "Hexa Mods"), `<service com.android.support.Launcher>` |
| 7 | Lib | hapus `libpairipcore.so` (tidak ada — diverifikasi); tambah `lib/arm64-v8a/libhexamods.so`; semua `lib/**/*.so` + `resources.arsc` disimpan uncompressed (extractNativeLibs=false default targetSdk 37) + `zipalign -p 4` |
| 8 | Rebuild | apktool b (decode & build FULL — manifest teks di-reencode; lib/.so tetap mentah) → repack STORED (.so/arsc) → zipalign → apksigner (keystore CI) |

GATE 1: LULUS — strategi + alasan + daftar file terdokumentasi di atas.
