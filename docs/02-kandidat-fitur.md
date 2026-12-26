# 02 — KANDIDAT FITUR (GATE 2)

Semua bukti = `dump_il2cpp.cs` line + RVA, dikonfirmasi identik di `dump_unity.cs`
(cross-check parser: 56.812 method, 0 mismatch). Rencana patch berbasis **hook inline**
(And64InlineHook via `HOOK_LIB`) — bukan tulis field, karena field kelas game tidak
lengkap di dump dan `il2cpp.h` tidak tersedia.

## Fitur final (indeks 0-13, urutan sesuai GetFeatureList, kategori tidak dihitung)

| # | Fitur | Tipe UI | Target (hook) | RVA | Bukti | Mekanisme | Status |
|---|---|---|---|---|---|---|---|
| 0 | God Mode | Toggle | `HeroHealth.TakeDamage(Transform, DamageRequest, out DamageResult)` → post-heal `RestoreHp(huge)` | 0x1E009B4 / 0x1DFFF6C | dump.cs:61455 / dump.cs:61425 | panggil orig (out param tetap valid) lalu heal max; + block `Die` 0x1E01AB4 (dump.cs:61485) + `IsDead`→false 0x1E04F28 (dump.cs:61689) | TERVERIFIKASI |
| 1 | One Hit Kill | Toggle | `EnemyHealth.TakeDamage(...)` → post `ForceHealth(0)` + `CheckHealthBreach` | 0x1D27728 / 0x1D275D0 / 0x1D286C0 | dump.cs:51776 / dump.cs:51752 / dump.cs:51803 | panggil orig, lalu paksa HP musuh 0 | TERVERIFIKASI |
| 2 | Freeze Enemy | Toggle | `EnemyAI.get_FinalAnimationSpeed` → 0f; `EnemyAI.EnableMove` → ret | 0x1D1FC60 / 0x1D204B8 | dump.cs:1294 / dump.cs:1327 | animasi musuh 0 + gerak tak pernah di-enable | TERVERIFIKASI |
| 3 | No Skill Cooldown | Toggle | `EC2HeroSkill.GetFinalCooldown(float)` → 0f; `HeroControl.UpdateSkillsCooldown` → ret | 0x1CC5D94 / 0x1DE54C4 | dump.cs:55003 / dump.cs:10357 | CD skill selalu 0, tick CD tidak jalan | TERVERIFIKASI |
| 4 | No Skill MP Cost | Toggle | `EC2HeroSkill.ManaCost(float)` → 0f | 0x1CC5D4C | dump.cs:54997 | biaya MP skill = 0 | TERVERIFIKASI |
| 5 | Infinite MP | Toggle | `HeroStatus.DrainMana(float)` → ret | 0x1E19B4C | dump.cs:11055 | MP tidak pernah berkurang | TERVERIFIKASI |
| 6 | Damage Multiplier | Slider 1–100 (def 15 = ×1.5) | `HeroControl.GetFinalBasicDamage` + `GetFinalSkillDamage` (kembali float) → `orig × mult` | 0x1DFBBC8 / 0x1DFBA5C | dump.cs:10534 / dump.cs:10531 | return float asli dikali faktor | TERVERIFIKASI |
| 7 | Attack Speed | Slider 1–100 (def 15 = ×1.5) | `HeroControl.SetAttackSpeed(float)` → `orig(instance, value × mult)`; instance dicapture | 0x1DF7248 | dump.cs:10054 | multiplier di jalur setter milik game | TERVERIFIKASI |
| 8 | Free Shopping | Toggle | `MenuShop.hGdt(int)` + `MenuShop.hRdt(int)` (cek gold/ruby cukup) → true | 0x1D74154 / 0x1D741B0 | dump.cs:14505 / dump.cs:14508 | toko selalu "cukup uang" | TERVERIFIKASI |
| 9 | Add Gold +100000 | Button | `GameManager.AddGold(string)` pada instance `GameManager` (dicapture via `Awake` 0x1E99D70, dump.cs:33381) | 0x1EB2ED4 | dump.cs:34398 | panggil API milik game sendiri (string amount, `il2cpp_string_new`) | TERVERIFIKASI |
| 10 | Add Ruby +1000 | Button | `GameManager.AddRuby(string)` | 0x1EB2F2C | dump.cs:34401 | idem | TERVERIFIKASI |
| 11 | Level Up | Button | `GameManager.LevelUp()` | 0x1EB3158 | dump.cs:34416 | idem | TERVERIFIKASI |
| 12 | Unlock All Costumes | Toggle | `GameManager.IsCostumeUnlocked(Item)` → true; `HeroLoadoutController.OwnedCostume(ItemInstance)` → true | 0x1EBD358 / 0x1FF6A2C | dump.cs:34851 / dump.cs:7102 | semua cek kepemilikan costume = true | TERVERIFIKASI |
| 13 | Free Hero Purchase | Toggle | `PartySelectionService.Purchase(HeroReference)` → true | 0x1D6A230 | dump.cs:57930 | beli hero selalu berhasil | TERVERIFIKASI |

14/14 fitur = 100% TERVERIFIKASI (ambang GATE 2: ≥ 85%) — **LULUS**.

## Kandidat dievaluasi tapi DITOLAK (dengan alasan)

| Fitur | Target | Alasan ditolak |
|---|---|---|
| Infinite Gold/Ruby (toggle) | Tidak ada setter/getter gold/ruby primitif di dump (nilai diobalik ACTk `ObscuredInt`, delegasi `gdtDel/rdtDel` GlobalUserData) | Tanpa layout pasti → melanggar aturan "tolak fitur yang butuh tulis ke struct tanpa layout pasti". Diganti fitur 8-10 (free shopping + tombol add resmi milik game) |
| Infinite Energy/Passes | Tidak ada kelas Energy/Pass di dump game (`ShopPremiumPassView` hanya UI; `BuyEventPass_Ads` terikat IAP) | DITOLAK — tidak ada titik hook aman |
| Instant Victory | `GameManager.SetGameOver` = game over, bukan menang; `StageCleared` per-mode (Instance/Trial/Special) tanpa jalur universal | DITOLAK — berisiko softlock tiap mode; tidak ada satu titik "victory" |
| Speed Hack (template lama) | Offset lama `0x1EF3838` TIDAK ADA di dump (grep = 0 match) | DITOLAK — offset dari versi lain (anti-pola). Diganti Attack Speed slider berbasis dump |
| Free Shopping (semua transaksi) via `ShopAdventureSupport.TryBuy`/`ShopGrowthTransactions.TryBuyWeekly` | Banyak cabang transaksi berbeda | Diganti jalur tunggal `MenuShop.hGdt/hRdt` (toko NPC/inventory shop) |
| Hook getter `ObscuredFloat` (mis. `get_FinalMoveSpeed`) | Return struct 12-byte via pointer | DITOLAK — return-nya bukan primitif (anti-pola 16) |
| Unlock All Weapons terpisah | `ListUnlockedWeapons` return List — bukan gate bool | Ter-coverage fitur 12 (slot weapon = CostumeSlot di EC2) |

## Risiko yang dicatat (tidak dinonaktifkan, aturan keras 12)

- ACTk (Anti-Cheat Toolkit) memakai `ObscuredInt/Float` untuk stat → kemungkinan deteksi obscurity
  bila nilai diubah langsung; desain kita **tidak menyentuh field**, hanya memanggil jalur API game,
  sehingga risiko ini minim namun tetap dicatat.
- PlayFab cloud save: perubahan gold/ruby bisa tersinkron ke cloud — gunakan fitur dengan sadar risiko.

GATE 2: LULUS — 14/14 fitur TERVERIFIKASI (100% ≥ 85%).
