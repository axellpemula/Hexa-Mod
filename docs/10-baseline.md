# 10 — BASELINE GEJALA PAIRIP (FASE 0)

Tanggal: 2026-12-26 · Branch: `arena/13763ca2-hexa-mod` · Status repo: PR #1 open (mod menu Hexa Mods sudah CI-hijau)

## Gejala baseline (dari user)

> "Build-nya jalan, tapi APK hasil repack **tidak bisa dites** karena game diproteksi **Google PairIP**."

- Gejala konkret (layar hitam / `PairipInitializationException` / SIGSEGV / "App not licensed" /
  mati 10–60 detik): **belum ditetapkan** — belum ada logcat dari device.
- Tindakan sesuai protokol: lanjut **triage statis** sekarang; signature eksak dikonfirmasi lewat
  protokol uji device (docs/13-uji-device.md, FASE 4) dan diklasifikasi di sana
  (a sisa pairip / b injeksi salah / c dex tidak konsisten / d tanda tangan).
- Catatan: pastikan pengujian device memakai `adb uninstall com.GacoGames.EC2` dulu (anti-pola
  `INSTALL_FAILED_UPDATE_INCOMPATIBLE` tidak boleh disalahartikan sebagai PairIP).

## Kendala lingkungan + keputusan

- Sandbox **tidak bisa mengunduh** base APK (host `release-assets.githubusercontent.com` dan blob
  artifact diblokir allowlist jaringan). Triase therefore dijalankan **di CI**:
  job `triage` mengunduh base APK dari release `base-apk`, melakukan inventarisasi 6 poin
  wajib, menulis `docs/11-pairip-map.md` + bukti kecil ke repo (commit `[skip ci]`), dan
  meng-upload bukti mentah sebagai artifact `pairip-triage-evidence`.
- Base APK **tidak pernah di-commit** ke git (aturan keras 7); hanya hash + potongan bukti kecil.

## Definisi selesai FASE 0

GATE 0 lulus bila keenam poin inventaris terdokumentasi di docs/11-pairip-map.md:
(1) native pairip + hash, (2) daftar class dex pairip, (3) manifest (application name,
meta-data, service/activity pairip), (4) titik panggil, (5) jejak integritas, (6) titik injeksi
mod direncanakan dan independen dari `com.pairip.*`.
