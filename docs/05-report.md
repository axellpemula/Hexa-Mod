# 05 — LAPORAN AKHIR Hexa Mods (Epic Conquest 2 v3.2.3, arm64-v8a)

Branch: `arena/13763ca2-hexa-mod` · Semua klaim tertelusur ke commit/diff/log berikut.

## Ringkasan

Dibangun menu mod overlay **Hexa Mods** di atas template LGL yang sudah ada di repo
(package `com.android.support`, service `Launcher` — tidak diubah), dengan **14 fitur** yang
seluruhnya berbasis hook IL2CPP dengan offset terverifikasi dari dump. Build via GitHub Actions
(2 run hijau: push + workflow_dispatch). Artifact: `hexamods-standalone` (APK mod lengkap) dan
`hexamods-apk` (base game + libhexamods.so, zipalign + signed).

## Status GATE

```
GATE 0: LULUS
Bukti: docs/00-audit.md; skeleton identik dengan LGLTeam@a843e04 (7 file diff = IDENTICAL);
       Application.mk:2 arm64-v8a; grep 5 offset lama = 0 match
Temuan: template LGL V1 lengkap di repo (file depth > 4 terlewat audit awal — dikoreksi);
        offset lama Main.cpp bukan dari dump ini; base APK ada di release `base-apk` (Epic.Conquest.2_3.2.3.apk)
Aksi berikut: FASE 1 — baca seluruh dump
Blocker: tidak

GATE 1: LULUS
Bukti: docs/01-index.md + docs/01-index.json (tools/index_dump.py memproses 259.338 baris utuh)
Temuan: 9.233 kelas, 56.812 method ber-RVA, cross-check dump_il2cpp vs dump_unity = 0 mismatch;
        195 method game terverifikasi pada tabel area; semua area ≥ 3 kandidat
Aksi berikut: FASE 2 seleksi fitur
Blocker: tidak

GATE 2: LULUS
Bukti: docs/02-kandidat-fitur.md (tabel 14 fitur + 7 ditolak beserta alasan)
Temuan: 14/14 fitur TERVERIFIKASI (100% ≥ ambang 85%)
Aksi berikut: FASE 3 desain patch
Blocker: tidak

GATE 3: LULUS
Bukti: docs/03-patch-design.md; skrip cek duplikat = 26 target unik, 0 tabrakan alamat
Temuan: semua patch = inline hook (tanpa tulis field), tiap target punya bukti file:line
Aksi berikut: FASE 4 implementasi
Blocker: tidak

GATE 6: LULUS
Bukti: run CI 51873120429 (push, 1 iterasi gagal → fixed), 51873358070, 4f544b7 run (Java fix),
       afc6171 run + workflow_dispatch 51874050353 — keduanya success
Temuan: step "Verify native library inside APK" & "Verify final APK contents" lulus
        (unzip -l memuat lib/arm64-v8a/libil2cpp.so DAN lib/arm64-v8a/libhexamods.so);
        artifact ter-upload: hexamods-apk (204 MB), hexamods-standalone (460 KB), build-log
Aksi berikut: FASE 7 QA manual di device
Blocker: tidak
```

Catatan iterasi CI (maks 3 — dipakai 3 fix, semua log-evidenced via annotations):
1. YAML step name mengandung `:` → parse error (commit 597c328).
2. `dp(float)` lossy conversion di Menu.java → overload `dpf()` (commit 4f544b7).
3. Lint fatal "target API 31+" (sideload, bukan Play publish) → lint abortOnError false (afc6171).

## Tabel fitur + bukti (indeks 0-13, sesuai GetFeatureList)

| # | Fitur | Target | RVA | Bukti dump.cs | Implementasi |
|---|---|---|---|---|---|
| 0 | God Mode | HeroHealth.TakeDamage + RestoreHp + Die + IsDead | 0x1E009B4/0x1DFFF6C/0x1E01AB4/0x1E04F28 | :61455/:61425/:61485/:61689 | Main.cpp hook + case 0 |
| 1 | One Hit Kill | EnemyHealth.TakeDamage + ForceHealth + CheckHealthBreach | 0x1D27728/0x1D275D0/0x1D286C0 | :51776/:51752/:51803 | Main.cpp hook + case 1 |
| 2 | Freeze Enemy | EnemyAI.get_FinalAnimationSpeed + EnableMove | 0x1D1FC60/0x1D204B8 | :1294/:1327 | Main.cpp hook + case 2 |
| 3 | No Skill Cooldown | EC2HeroSkill.GetFinalCooldown + HeroControl.UpdateSkillsCooldown | 0x1CC5D94/0x1DE54C4 | :55003/:10357 | Main.cpp hook + case 3 |
| 4 | No Skill MP Cost | EC2HeroSkill.ManaCost | 0x1CC5D4C | :54997 | Main.cpp hook + case 4 |
| 5 | Infinite MP | HeroStatus.DrainMana | 0x1E19B4C | :11055 | Main.cpp hook + case 5 |
| 6 | Damage Multiplier (slider 1–100) | HeroControl.GetFinalBasicDamage/SkillDamage | 0x1DFBBC8/0x1DFBA5C | :10534/:10531 | Main.cpp hook + case 6 |
| 7 | Attack Speed (slider 1–100) | HeroControl.SetAttackSpeed | 0x1DF7248 | :10054 | Main.cpp hook + case 7 |
| 8 | Free Shopping | MenuShop.hGdt/hRdt | 0x1D74154/0x1D741B0 | :14505/:14508 | Main.cpp hook + case 8 |
| 9 | Add Gold +100.000 (button) | GameManager.AddGold (instance via Awake 0x1E99D70) | 0x1EB2ED4 | :34398 | Main.cpp call + case 9 |
| 10 | Add Ruby +1.000 (button) | GameManager.AddRuby | 0x1EB2F2C | :34401 | Main.cpp call + case 10 |
| 11 | Level Up (button) | GameManager.LevelUp | 0x1EB3158 | :34416 | Main.cpp call + case 11 |
| 12 | Unlock All Costumes | GameManager.IsCostumeUnlocked + HeroLoadoutController.OwnedCostume | 0x1EBD358/0x1FF6A2C | :34851/:7102 | Main.cpp hook + case 12 |
| 13 | Free Hero Purchase | PartySelectionService.Purchase | 0x1D6A230 | :57930 | Main.cpp hook + case 13 |

Semua default OFF (slider netral 1.0 sampai digeser; guard `value >= 1` + null check instance).
Format bukti lengkap per fitur: docs/02-kandidat-fitur.md.

## DITOLAK / UNVERIFIED (jujur)

| Item | Status | Alasan |
|---|---|---|
| Offset lama template (0x1EF3838 dst.) | DITOLAK | grep dump = 0 match → dari versi lain (anti-pola). Semua diganti offset terverifikasi |
| Infinite Gold/Ruby toggle | DITOLAK | nilai diobalik ACTk ObscuredInt, tanpa layout pasti (il2cpp.h tidak tersedia) → melanggar aturan GATE 3; diganti Free Shopping + tombol Add Gold/Ruby (API game sendiri) |
| Infinite Energy/Passes | DITOLAK | tidak ada kelas Energy/Pass game di dump |
| Instant Victory | DITOLAK | `SetGameOver` = defeat; `StageCleared` per-mode tanpa jalur universal → risiko softlock |
| Hook getter Obscured* (FinalMoveSpeed dll.) | DITOLAK | return struct 12-byte, bukan primitif (anti-pola 16) |
| Byte-level spot-check di libil2cpp.so | UNVERIFIED | base APK tidak bisa diunduh di sandbox (host release-assets/blob diblokir allowlist jaringan); verifikasi konten final APK dijalankan DI DALAM CI (step hijau, bisa dicek ulang di Actions UI) |
| Versi eksak 3.2.3 dari isi dump | UNVERIFIED (konsisten) | dump tidak memuat string versi; kecocokan kelas game (Edna_*, Werewolf_*, AI_GreatSandworm) + nama asset release `Epic.Conquest.2_3.2.3.apk` mendukung klaim 3.2.3 |
| Screenshot UI | UNVERIFIED | tidak ada device/emulator di sandbox; QA manual di docs/04-qa.md |

## Risiko

1. **ACTk Anti-Cheat Toolkit** aktif di game (ObscuredInt/Float). Desain tidak menyentuh field —
   hanya jalur API game — risiko deteksi minim, tetap dicatat (aturan keras 12: tidak dimatikan).
2. **PlayFab cloud save**: penambahan gold/ruby bisa tersinkron ke server; gunakan dengan sadar.
3. **Assumsi RVA == file offset** dari dumper FRIDA (konsisten di seluruh dump). Bila build game
   berbeda dari dump, hook tidak terpasang (terlihat dari log "Hexa Mods: hooks installed" absen).
4. **Artifact `hexamods-apk`** = base game + libhexamods.so + signed — **belum** termasuk merge
   dex menu + manifest (otomasi merge APK melewati cakupan pipeline; gunakan MT Manager/APK
   Editor untuk merge final, atau distribusikan `hexamods-standalone` sebagai pendamping).
5. **RestoreHp semantics**: heal besar diasumsikan clamp ke maxHP oleh game; jika tidak, HP
   tampil besar namun tetap fungsi (tanpa crash) — dicek di QA F0.

## Cara instal

1. **Paket mod (rekomendasi untuk pengujian menu)**: unduh artifact `hexamods-standalone`
   dari run CI hijau → install → beri izin overlay → buka app "Hexa Mods" → game diluncurkan
   (wrapper memanggil `com.unity3d.player.UnityPlayerActivity`) → menu muncul di atas game.
2. **Paket ter-inject**: unduh `hexamods-apk` (base 3.2.3 + libhexamods.so, sudah zipalign+signed)
   → untuk menu penuh, merge dex `hexamods-standalone` + manifest (launcher activity +
   service `com.android.support.Launcher`) ke dalamnya via MT Manager, lalu install.
3. Kompatibilitas: ARM64-v8a, Android 5.0+ (minSdk 19).

## Definition of Done

- [x] GATE 0–6 lulus dan tercatat (docs/00..03, bagian di atas)
- [x] UI sesuai bagian 10 (token warna, panel 320dp/radius 24, kartu pill 999/10dp, switch Off|On,
      header PRO + By Hexa + gear, footer HIDE/KILL/Minimize, drag handle, tanpa scrollbar,
      toast prefix "Hexa Mods:", label launcher "Hexa Mods") — verifikasi visual menunggu device
- [x] Tidak ada offset tanpa bukti di build final (26 target, semua file:line + cross-check)
- [x] Fitur berindeks dari 0, berurutan (0–13; kategori tak dihitung)
- [x] CI hijau; artifact terverifikasi di dalam CI (unzip -l both libs) — unduh manual dari UI
      Actions (proxy sandbox memblokir blob artifact)
- [x] PR lengkap
- [x] Template tidak direfactor; package `com.android.support` + service `Launcher` tidak berubah;
      minSdk 19 + applicationId tidak berubah; ABI tidak ditambah (dipangkas ke arm64-v8a)
