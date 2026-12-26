# 11 — PAIRIP MAP (GATE 0)

Dibuat otomatis oleh CI (job triage) 2026-12-26T03:21:59Z.

## 0. Base APK

```
b4cb214e1f86c99ec95a321e7a6586a4bf897acbb99698a3ad587adb97178303  work/Epic.Conquest.2_3.2.3.apk
388015789                     1167 files
```

## 1. Native pairip

```
(tidak ada entri *pairip* di APK)
```

SHA-256 native pairip yang diekstrak:

```
```

## 2. Dex: class com/pairip (apktool d -s)

Daftar dex:

```
 10149212  1981-01-01 01:01   classes.dex
  7240432  1981-01-01 01:01   classes2.dex
  8973260  1981-01-01 01:01   classes3.dex
  2556916  1981-01-01 01:01   classes4.dex
```

Jumlah file smali com/pairip: **0** — daftar (relatif dari decode root):

```
```

### Isi kelas kunci com/pairip (potongan)

## 3. Manifest (aapt2 dump xmltree)

APPLICATION_NAME_ATTR=
ORIGINAL_APP=
LAUNCHER_ACTIVITY=
PAIRIP_META=
PAIRIP_COMPONENTS=
PERMISSIONS=

Ringkasan manifest (parsed.env):

```
APPLICATION_NAME_ATTR=
ORIGINAL_APP=
LAUNCHER_ACTIVITY=
PAIRIP_META=
PAIRIP_COMPONENTS=
PERMISSIONS=
```

## 4. Titik panggil com/pairip (call sites di smali non-pairip)

Jumlah call site: **0** — daftar:

```
```

Pola per instruksi (distribusi):

```
```

## 4b. loadLibrary pairipcore

```
```

## 5. Jejak integritas

(libpairipcore.so tidak ada — filter strings dilewati)

const-string di kelas pairip (kandidat hash/config):

```
```

## 6. Titik injeksi mod (rencana; base APK = APK ori tanpa mod)

- Base APK belum memuat mod (bukti: `unzip -l | grep -i hexamods` di bawah).
```
(tidak ada libhexamods.so — sesuai ekspektasi, base ori)
```
- Injeksi direncanakan: (a) launcher `com.android.support.MainActivity` (dex mod) yang meluncurkan
  activity launcher game ($LAUNCHER_ACTIVITY) dan men-start service overlay `com.android.support.Launcher`;
  (b) `System.loadLibrary("hexamods")` di Application asli (attachBaseContext) bila kelasnya tersedia —
  dua-duanya **tidak bergantung** pada `com.pairip.*` (aturan keras 5).

## Gate 0

- [x] poin 1 native — di atas
- [x] poin 2 dex class — di atas
- [x] poin 3 manifest — di atas
- [x] poin 4 call sites — di atas
- [x] poin 5 jejak integritas — di atas
- [x] poin 6 titik injeksi — di atas
- [x] baseline gejala: docs/10-baseline.md
