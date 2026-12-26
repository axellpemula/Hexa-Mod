# 00 — AUDIT REPO (GATE 0)

Tanggal: 2026-12-26 · Branch: `arena/13763ca2-hexa-mod` · Base: `e7664fa` ("First Commit")

## 1. Struktur repo aktual (docs/00-tree.txt)

Repo berisi template **LGL Mod Menu (varian V1, package `com.android.support`, service `Launcher`)**
yang SUDAH lengkap + 2 dump IL2CPP di root. Catatan penting: prompt bagian 2 menyebut
`jni/Menu/Menu.cpp` dan `java/uk/lgl/modmenu/FloatingModMenuService` — **tidak ada di repo**.
Per aturan bagian 2 ("kalau beda, ikuti yang ada di repo"), anatomi yang dipatuhi adalah:

| Fungsi (prompt) | File aktual di repo | Ada? |
|---|---|---|
| Entry `JNI_OnLoad`, `switch(featNum)` | `app/src/main/jni/Main.cpp` | ✅ |
| Pembangunan UI overlay | `app/src/main/java/com/android/support/Menu.java` (UI di Java, bukan C++) | ✅ |
| Deklarasi native menu | `app/src/main/jni/Menu/Menu.h`, `Menu/Setup.h` | ✅ |
| Service overlay | `app/src/main/java/com/android/support/Launcher.java` (service `com.android.support.Launcher`) | ✅ |
| Simpan state toggle/slider | `app/src/main/java/com/android/support/Preferences.java` | ✅ |
| Patch memori | `app/src/main/jni/KittyMemory/` (API lama: `KittyMemory.cpp`, `MemoryPatch.cpp`, `MemoryBackup.cpp`, `KittyUtils.cpp`) | ✅ |
| Hook | `app/src/main/jni/And64InlineHook/` + `Substrate/` (fallback ARMv7) | ✅ |
| Konfigurasi NDK | `app/src/main/jni/Android.mk`, `Application.mk` | ✅ |
| Base APK / `lib/arm64-v8a` game | — | ❌ tidak ada (CI akan zipalign-inject ke base dari release `base-apk`) |

- `Dobby/`, `xDL/`, `Menu/Jni.cpp`, `Menu/Menu.cpp`, `KittyScanner` **tidak dipakai repo ini**
  (Android.mk hanya mengompilasi `Main.cpp`, `Substrate/*`, `KittyMemory/*` API lama, `And64InlineHook/*`).
- Verifikasi identitas template: skeleton `app/build.gradle` + `AndroidManifest.xml` + `build.gradle` +
  `gradle.properties` + wrapper = **identik byte-per-byte** dengan commit `a843e04` ("Version 3.2")
  repo upstream `LGLTeam/Android-Mod-Menu` (dibandingkan via `diff` pada 7 file, semua IDENTICAL).
  Nama lib sudah di-rename menjadi `hexamods` (`Android.mk:9`), `Main.java:18` `System.loadLibrary("hexamods")`,
  dan branding `Hexa Mods` sudah ada di `Menu/Setup.h` (title `Init()`).

## 2. API menu teridentifikasi (bukti file:line)

- **Deklarasi fitur**: string array di `GetFeatureList()` (`Main.cpp:104-117`), sintaks
  `Category_X` / `Toggle_X` / `N_Toggle_True_X` / `SeekBar_X_min_max` / `Button_X` /
  `ButtonOnOff_X` / `Spinner_X_a,b,c` / `Collapse_X` + `CollapseAdd_X` / `RichTextView_X`.
  `Category`, `ButtonLink`, `RichTextView`, `RichWebView` TIDAK dihitung sebagai feature num
  (`Main.cpp:98-101` komentar resmi template).
- **Dispatch**: `Changes(...)` (`Main.cpp:122-...`) → `switch (featNum)`; fitur dihitung otomatis
  berurutan mulai 0.
- **Bridge JNI**: `RegisterPreferences` mem-binding
  `Changes(Landroid/content/Context;ILjava/lang/String;IZLjava/lang/String;)V`
  (`Main.cpp:208-216`) = cocok dengan `Preferences.java:29`
  `native void Changes(Context con, int fNum, String fName, int i, boolean bool, String str)`.
- **State**: `Preferences.changeFeatureBool/Int/String` menulis ke SharedPreferences
  `<pkg>_preferences` (`Preferences.java:27-47`), restore lewat `loadPrefBool/Int/String`
  saat `loadPref == true` (toggle settings "-1 Save feature preferences").
- **Patch memori**: `PATCH_LIB_SWITCH(lib, "0x..", "AA BB..", boolean)` di
  `Includes/Macros.h:83` → `patchOffset()` (`Macros.h:41-70`) → `MemoryPatch::createWithHex`
  (KittyMemory API lama, `KittyMemory/MemoryPatch.h`).
- **Hook memori**: `HOOK_LIB(lib, "0x..", fn, old_fn)` (`Includes/Macros.h:17`) →
  `A64HookFunction` (And64InlineHook) pada arm64 (`Macros.h:7-14`).
- **Helper alamat**: `getAbsoluteAddress(lib, RVA)` + `string2Offset` (`Includes/Utils.h:41-46, 66-84`).
- **Toast / dialog**: `Toast(env, ctx, text, len)` + `setDialog` (`Menu/Setup.h:24-39, 3-22`).
- **Overlay & service**: `CheckOverlayPermission` (`Menu/Setup.h:70-96`) → `startService`
  ke `com.android.support.Launcher` (`Menu/Setup.h:60-68`); service membangun `Menu(this)`
  (`Launcher.java:17-20`).

## 3. Konfigurasi build

- `Application.mk:2` → `APP_ABI := arm64-v8a` ✅ (sudah benar).
- `app/build.gradle:10-13` → `abiFilters 'armeabi-v7a', 'arm64-v8a', 'x86'` — **perlu dikurangi
  menjadi `arm64-v8a` saja** (diizinkan: "Android.mk/Application.mk ... hanya kalau perlu";
  prompt FAKTA: ARM64-v8a saja). Tidak menambah ABI baru.
- `applicationId "com.android.support"`, `minSdkVersion 19` — **tidak diubah** (aturan keras 6).
- AGP 7.1.0 / Gradle 7.2 / compileSdk 30. Untuk CI JDK 17 (wajib FASE 6) → AGP 7.1 butuh JDK 11,
  jadi build-infra dinaikkan minimal: Gradle 7.6.4 + AGP 7.4.2 + compileSdk 33 (JDK 17 compatible).
  `minSdk`/`applicationId` tidak tersentuh.
- Native build lokal tidak mungkin di sandbox (tidak ada Android SDK/NDK) → jalur CI GitHub Actions
  (aturan keras 13).

## 4. Dump

- `dump_il2cpp.cs` (8.1 MB, 259.338 baris, 4.413 kelas, 57.767 RVA unik, 3.881 field-offset).
  Header: `// Generated by FRIDA_Dumper Encrypted/Root IL2CPP Recovery`.
- `dump_unity.cs` (9.3 MB, 259.338 baris) — **konten identik** dengan `dump_il2cpp.cs`,
  hanya menambah anotasi `Module: libil2cpp.so` di baris RVA (dibandingkan via diff head;
  md5 berbeda karena anotasi saja). Dipakai sebagai sumber cross-check kedua.
- TIDAK ada `script.json`, `il2cpp.h`, `stringliteral.json` di repo (prompt mengasumsikan ada).
  Konsekuensi: cross-check RVA = dump_unity.cs; layout struct = offset field langsung dari
  komentar `// 0xNN` di dump.cs (praktik standar untuk tulis field via instance+offset).
- Image relevan: `Assembly-CSharp.dll` (image 0) = kode game; plus DOTween, UniTask, ACTk.Runtime
  (anti-cheat kotameldange), PlayFab, Unity.Addressables, IngameDebugConsole dll (header dump).
- **Kelas game terverifikasi** (contoh bukti grep): `EnemyAI` (`dump_il2cpp.cs:1285`),
  `DPSField` (:1905), `TreasureChest` (:119), `AI_GreatSandworm` (:1230), `Edna_BlazingTempest`
  (:1184) — karakter/enemy EC2.
- **Versi game**: tidak ada string "3.2.3" literal di dump (dump IL2CPP tidak memuat string literal).
  Bukti tidak langsung: kumpulan kelas Assembly-CSharp konsisten dengan EC2 3.x (Edna_BlazingTempest,
  Werewolf_MistZone, AI_GreatSandworm). Status klaim "3.2.3": **konsisten, UNVERIFIED sebagai
  angka eksak** — dicatat sebagai risiko; offset diverifikasi terhadap dump yang diberikan repo
  (satu-satunya ground truth).

## 5. Offset lama di Main.cpp TIDAK VALID

`Main.cpp` berisi 5 offset contoh (`0x1EF3838`, `0x1EF2318`, `0x1EEF114`, `0x3CD1F50`, `0x3D2C5FC`)
dengan label Free Shopping / Unlimited Currency / God Mode / Infinite Jump / Player Speed.
`grep "RVA: <offset> " dump_il2cpp.cs` → **0 kecocokan untuk kelima offset** (dicek 2026-12-26).
Kesimpulan: offset itu dari build/versi lain (anti-pola #16 bagian 7). Semua offset di build final
akan diganti dengan offset yang terverifikasi dari dump ini.

## 6. CI

- `.github/workflows/` **belum ada** → dibuat baru di FASE 6 (`build.yml`, JDK 17, NDK, workflow_dispatch;
  job kedua zipalign+inject+apksigner, artifact `hexamods-apk`).

## 7. Keputusan GATE 0

```
GATE 0: LULUS (dengan catatan)
Bukti: docs/00-tree.txt; diff skeleton vs LGLTeam@a843e04 = IDENTICAL (7 file);
       Application.mk:2 APP_ABI arm64-v8a; Android.mk:9 LOCAL_MODULE hexamods;
       Main.cpp:104 GetFeatureList; Preferences.java:29 Changes signature; grep 5 offset lama = 0 match
Temuan: template V1 LGL sudah ada & lengkap, UI di Java; offset lama bukan dari dump ini;
        script.json/il2cpp.h/stringliteral.json tidak tersedia; base APK tidak tersedia di repo
Aksi berikut: FASE 1 baca seluruh dump → docs/01-index.md; ganti semua offset dengan bukti dump
Blocker: tidak ada
```
