# 13 — PROTOKOL UJI DEVICE (GATE 4)

Status CI: run `51896868106` — 3/3 job hijau (triage / build / harden), **GATE STATIS 7/7 LULUS**
(bukti re-checkable: `docs/harden/verify.log` — commit `7da43e1`).

## 4.1 APK yang diuji

| File | Sumber | Keterangan |
|---|---|---|
| `hexamods-test.apk` (~204 MB) | Artifact **hexamods-test** dari run `51896868106` | Hasil Strategi B: pairip dibuang total + mod diinjeksi + zipalign + apksigner (keystore CI hexa.jks) |
| `rollback-1-base-original.apk` | Artifact yang sama | Salinan base APK **sebelum bypass** (rollback artifact — aturan wajib) |
| `verify.log` | Artifact yang sama + `docs/harden/verify.log` | Bukti gate + hex asli→pengganti semua patch |

Cara unduh: buka https://github.com/axellpemula/Hexa-Mod/actions/runs/51896868106 → bagian
**Artifacts** → `hexamods-test` → ekstrak ZIP → 3 file di atas.

sha256 penting (lihat `verify.log`): base ori `b4cb214e…178303`, mod standalone `717f7492…cb28b2`,
libil2cpp.so final = ori `0cfdb96d…8629f` (SAMA — by design, native tidak dipatch).

## 4.2 Persiapan (WAJIB — urutan tidak boleh dibalik)

1. **BACKUP data game** bila ada (uninstall menghapus data lokal; game online-nya Gaco).
2. **UNINSTALL dulu Epic Conquest 2 versi Play ori** — signature CI (hexa.jks) BERBEDA dari
   Play Store. Tanpa uninstall → `INSTALL_FAILED_UPDATE_INCOMPATIBLE` → **INI BUKAN PairIP**,
   jangan salah diagnosis (anti-pola #8).
3. Perangkat uji: arm64-v8a, Android 10+ (minSdk 29). Izin "Install unknown apps" untuk
   file manager/browser yang dipakai.
4. `adb` siap di PC (atau Termux + `adb pair/connect` bila tanpa PC). Debugging USB ON.

## 4.3 Install

```
adb install -r hexamods-test.apk        # atau tap file di file manager
```

Hasil diharapkan: **Success** (bila gagal, catat PERSIS pesan errornya — jangan parafrase).

Cek pasca-install (opsional, bukti tambahan):

```
adb shell dumpsys package com.GacoGames.EC2 | grep -E "versionName|installer|SYSTEM_ALERT"
```
Harap: `versionName=3.2.3`, permission `android.permission.SYSTEM_ALERT_WINDOW` tercantum.

## 4.4 Protokol uji (5 tahap — semua tahap WAJIB, logcat berjalan sejak sebelum tahap 1)

Bersihkan log lama dulu: `adb logcat -c`

### Tahap 1 — STARTUP COLD
1. `adb logcat -c` → buka **Epic Conquest 2** dari launcher.
2. Tunggu sampai main menu game tampil penuh (Unity splash → menu).
3. Simpan log: `adb logcat -d > log/t1-startup.log`

**PASS bila:** game sampai main menu; **tidak ada** `AndroidRuntime: FATAL` pada proses
`com.GacoGames.EC2`; **nol kejadian string `pairip`/`LicenseCheck`/`licensecheck`** di log
proses game; **tidak ada** activity `com.pairip.*` tampil.

### Tahap 2 — MENU HEXA MODS MUNCUL
4. Tetap di main menu: harap **overlay "Hexa Mods" muncul sendiri** (dark glass, header PRO,
   tombol HIDE/KILL/Minimize) — auto-start dari HexaApp bila izin overlay sudah granted.
5. Bila overlay TIDAK muncul: Settings → Apps → Epic Conquest 2 → **Display over other apps →
   Allow** → force-close game → buka lagi (sekali ini saja, lalu catat sebagai temuan UX).
6. Toggle 2–3 fitur mod (mis. God Mode idx 0, One Hit Kill idx 1) → masuk battle lihat efek.
7. `adb logcat -d > log/t2-menu.log`

**PASS bila:** overlay tampil & bisa digeser; toast "Hexa Mods: Menu aktif" pernah muncul;
tidak ada FATAL baru.

### Tahap 3 — IDLE 3 MENIT (deteksi re-check berkala pairip)
8. Diamkan game di main menu **3 menit persis** (jangan sentuh). PairIP versi tertentu punya
   `LicenseClient$DelayedTaskExecutor` (re-check berkala) — di APK ini class-nya SUDAH DIHAPUS,
   tahap ini membuktikan tidak ada efek sisa.
9. `adb logcat -d > log/t3-idle3m.log`

**PASS bila:** game tetap hidup (proses PID sama sejak t1); tidak ada crash/dialog license;
log bebas `pairip`.

### Tahap 4 — SIKLUS BACKGROUND/FOREGROUND
10. Tombol Home (game ke background) → tunggu 10 detik → buka lagi game dari recents.
11. Ulangi 3× siklus Home↔game.
12. `adb logcat -d > log/t4-bgfg.log`

**PASS bila:** game kembali ke state yang sama tiap kali; overlay menu tetap ada setelah
kembali; tidak ada FATAL; tidak ada dialog/exit berbau lisensi.

### Tahap 5 — MASUK BATTLE + FITUR MOD
13. Mulai battle (stage mana pun). Dengan God Mode + One Hit Kill aktif: hero tidak mati,
    musuh mati sekali kena.
14. Coba skill (cek No Cooldown idx 3 / No MP Cost idx 4), buka shop (Free Shop idx 8) bila ada.
15. Sisakan 30 detik di battle → keluar ke menu.
16. `adb logcat -d > log/t5-battle.log`

**PASS bila:** efek mod terasa (nilai sesuai fitur); game tidak crash saat keluar-masuk battle;
log bebas `pairip`.

## 4.5 Kriteria GATE 4 (kesimpulan)

GATE 4 **LULUS** bila SEMUA benar:
- [ ] T1 startup tanpa FATAL, nol jejak `pairip`
- [ ] T2 menu overlay muncul & interaktif
- [ ] T3 idle 3 menit tanpa crash/dialog lisensi
- [ ] T4 siklus bg/fg 3× tanpa crash, menu tetap ada
- [ ] T5 battle jalan + efek mod terasa
- [ ] `grep -i pairip log/*.log` = kosong (atau hanya baris yang dijelaskan)

Bila ada yang gagal: kumpulkan `log/t*.log` + screenshot + pesan error persis → laporkan
(lihat 4.6). JANGAN menebak penyebab; bukti dulu.

## 4.6 Template laporan balikan

```
DEVICE: <model>, Android <versi>, arm64
BUILD: hexamods-test @ run 51896868106
INSTALL: <Success / pesan error persis>
T1 startup: <PASS/FAIL + 1 kalimat>
T2 menu:    <PASS/FAIL + 1 kalimat>
T3 idle 3m: <PASS/FAIL + 1 kalimat>
T4 bg/fg:   <PASS/FAIL + 1 kalimat>
T5 battle:  <PASS/FAIL + fitur mana yang terasa / tidak>
LOG: <tempel output `grep -i "pairip\|FATAL" log/*.log` atau tautkan file>
```

## 4.7 Rollback

Bila perlu kembali ke kondisi sebelum uji:
1. `adb uninstall com.GacoGames.EC2`
2. Install `rollback-1-base-original.apk` (base ori, tanpa mod — sha256 `b4cb214e…`).
3. (Opsional) restore dari Play Store untuk update berikutnya.

## 4.8 Anti-pola yang HARUS dihindari saat uji (dari prompt)

- Install tanpa uninstall versi Play → `INSTALL_FAILED_UPDATE_INCOMPATIBLE` **bukan** PairIP.
- Menyebut "bisa dites" tanpa menyertakan logcat → tidak dihitung sebagai bukti GATE 4.
- Menghakimi PairIP dari satu crash sembarang → crash harus dibaca stack-nya dulu
  (`AndroidRuntime: FATAL ... at com.pairip.*` baru berarti pairip; `at com.unity3d.*` bukan).
- Idle di home screen HP (bukan di main menu game) → tidak menguji re-check pairip.
