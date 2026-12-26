# 03 — DESAIN PATCH (GATE 3)

## Prinsip

- **Mekanisme utama: inline hook** (And64InlineHook, `HOOK_LIB` dari `Includes/Macros.h:17`)
  dipasang **sekali** di `hack_thread` saat `libil2cpp.so` loaded. Toggle ON/OFF **bukan** memasang/
  melepas patch byte, melainkan flag global yang dibaca di dalam fungsi hook → idempoten, aman
  dipanggil berulang, dan tidak pernah menimpa byte dua kali.
- Tidak ada tulis field (layout struct game tidak lengkap di dump; `il2cpp.h` tidak tersedia).
- Tidak ada patch statis `RET`-style — semua fitur lewat fungsi hook yang memanggil `orig`.
- Setiap hook punya **null check instance** (anti-pola "tulis field tanpa null check" dihindari).
- String untuk `AddGold/AddRuby` dibuat via `il2cpp_string_new` (API publik `libil2cpp.so`,
  di-resolve dengan `dlsym` — bukan offset, tidak butuh bukti RVA).

## File offset

Dumper FRIDA menulis `RVA == Offset` (bukti: setiap komentar RVA di dump menampilkan
`RVA: 0x… Offset: 0x…` bernilai sama). Untuk Unity ARM64 `libil2cpp.so` segmen executable,
`file_offset = RVA - text_base + text_file_offset = RVA` di sistem koordinat dump →
**offset yang dipakai hook = RVA dump**. Rumus umum tetap dicatat:
`file_offset = RVA - 0x10000000(text_base) + 0x10000000(text_file_off) = RVA`.

## Tabel patch (26 target, semua unik — dicek otomatis, 0 tabrakan)

| Target | RVA | Jenis | Perilaku ON | Perilaku OFF | Bukti dump.cs |
|---|---|---|---|---|---|
| `HeroHealth.TakeDamage` | 0x1E009B4 | hook | panggil `orig`, lalu `RestoreHp(this, 99999999f, false)`; jika HP<=0 juga cegah mati | orig saja | :61455 |
| `HeroHealth.RestoreHp(float,bool)` | 0x1DFFF6C | call (fungsi game, dipanggil dari hook #1 via pointer) | — | — | :61425 |
| `HeroHealth.Die` | 0x1E01AB4 | hook | `return` (kematian diblok) | orig | :61485 |
| `HeroHealth.IsDead` | 0x1E04F28 | hook | `return false` | orig | :61689 |
| `EnemyHealth.TakeDamage` | 0x1D27728 | hook | panggil `orig`, lalu `ForceHealth(this,0f)` + `CheckHealthBreach(this)` | orig saja | :51776 |
| `EnemyHealth.ForceHealth` | 0x1D275D0 | call | — | — | :51752 |
| `EnemyHealth.CheckHealthBreach` | 0x1D286C0 | call | — | — | :51803 |
| `EnemyAI.get_FinalAnimationSpeed` | 0x1D1FC60 | hook | `return 0f` | orig | :1294 |
| `EnemyAI.EnableMove` | 0x1D204B8 | hook | `return` (tanpa orig) | orig | :1327 |
| `EC2HeroSkill.GetFinalCooldown` | 0x1CC5D94 | hook | `return 0f` | orig | :55003 |
| `EC2HeroSkill.ManaCost` | 0x1CC5D4C | hook | `return 0f` | orig | :54997 |
| `HeroControl.UpdateSkillsCooldown` | 0x1DE54C4 | hook | `return` (tick CD berhenti) | orig | :10357 |
| `HeroStatus.DrainMana` | 0x1E19B4C | hook | `return` | orig | :11055 |
| `HeroControl.GetFinalBasicDamage` | 0x1DFBBC8 | hook | `return orig × mult` | orig | :10534 |
| `HeroControl.GetFinalSkillDamage` | 0x1DFBA5C | hook | `return orig × mult` | orig | :10531 |
| `HeroControl.SetAttackSpeed` | 0x1DF7248 | hook | capture instance; `orig(this, val×mult)` | capture + orig | :10054 |
| `HeroControl.MovementUpdate` | 0x1DE4F58 | hook | capture instance (per frame) | capture + orig | :10078 |
| `MenuShop.hGdt` | 0x1D74154 | hook | `return true` | orig | :14505 |
| `MenuShop.hRdt` | 0x1D741B0 | hook | `return true` | orig | :14508 |
| `GameManager.Awake` | 0x1E99D70 | hook | capture instance | capture + orig | :33381 |
| `GameManager.AddGold` | 0x1EB2ED4 | call (button) | `AddGold(gm, "100000")` | — | :34398 |
| `GameManager.AddRuby` | 0x1EB2F2C | call (button) | `AddRuby(gm, "1000")` | — | :34401 |
| `GameManager.LevelUp` | 0x1EB3158 | call (button) | `LevelUp(gm)` | — | :34416 |
| `GameManager.IsCostumeUnlocked` | 0x1EBD358 | hook | `return true` | orig | :34851 |
| `HeroLoadoutController.OwnedCostume` | 0x1FF6A2C | hook | `return true` | orig | :7102 |
| `PartySelectionService.Purchase` | 0x1D6A230 | hook | `return true` | orig | :57930 |

## Relevansi opcode (referensi ARM64, dipakai compiler di dalam hook body — bukan patch byte)

| Kebutuhan | Instruksi yang dihasilkan | Word | Bytes |
|---|---|---|---|
| `IsDead` → false | `MOV W0, #0; RET` | 0x52800000, 0xD65F03C0 | `00 00 80 52 C0 03 5F D6` |
| `hGdt/hRdt/IsCostumeUnlocked/OwnedCostume/Purchase` → true | `MOV W0, #1; RET` | 0x52800020 | `20 00 80 52 C0 03 5F D6` |
| `get_FinalAnimationSpeed/GetFinalCooldown/ManaCost` → 0.0f | `MOV W0, WZR; RET` (s0 = 0 via `FMOV S0, WZR`-equivalent) | — | — |
| void-guard (Die/EnableMove/DrainMana/UpdateSkillsCooldown) | `RET` langsung | 0xD65F03C0 | `C0 03 5F D6` |

Catatan: nilai `true/false/0` di atas dihasilkan **compiler C++** di hook body
(anti-pola "MOV W0,#1 di method yang return-nya bukan bool" otomatis aman karena
signature fungsi pointer mengikuti return type asli — bool hook, float hook, void hook).

## And64InlineHook & byte

- Hook inline menimpa **4 instruksi pertama (16 byte)** di target dengan cabang ke trampoline;
  byte asli dipindah ke trampoline. Toggle tidak mengubah byte apa pun (flag runtime).
- Tidak ada dua hook menimpa alamat yang sama (26 target unik — dicek skrip Python, hasil NONE).

## Instance capture

- `g_GM` ← `GameManager.Awake` (0x1E99D70) — sekali per lifecycle.
- `g_HeroControl` ← `HeroControl.MovementUpdate` (0x1DE4F58) — dipanggil per frame; capture
  pertama lalu tetap.
- Tombol (Add Gold/Ruby/Level Up) memakai `g_GM`; jika NULL → toast peringatan "masuk game dulu".

## Guard & default

- Semua fitur **default OFF** (`Preferences` default false; slider default 15).
- Setiap hook body diawali `if (instance != NULL && <flag>)`.
- Slider dikonversi `mult = value / 10.0f` → 15 = 1.5×, 100 = 10.0×; value=10 = normal.

GATE 3: LULUS — semua patch punya alamat + bukti line + mekanisme + tidak ada tabrakan alamat.
