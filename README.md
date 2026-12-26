# Hexa Mods

Mod menu overlay untuk **Epic Conquest 2 v3.2.3** (`com.GacoGames.EC2`) — engine Unity IL2CPP,
ABI **arm64-v8a**, tanpa root. Dibangun di atas template LGL mod menu (package
`com.android.support`, service `Launcher`) yang sudah ada di repo.

## Fitur (indeks 0–13, semua offset terverifikasi dari `dump_il2cpp.cs` + cross-check `dump_unity.cs`)

**COMBAT & GAMEPLAY**
0. God Mode — `HeroHealth.TakeDamage` @0x1E009B4 (+ Die/IsDead guard)
1. One Hit Kill — `EnemyHealth.TakeDamage` @0x1D27728
2. Freeze Enemy — `EnemyAI` @0x1D1FC60 + @0x1D204B8
3. No Skill Cooldown — `EC2HeroSkill.GetFinalCooldown` @0x1CC5D94
4. No Skill MP Cost — `EC2HeroSkill.ManaCost` @0x1CC5D4C
5. Infinite MP — `HeroStatus.DrainMana` @0x1E19B4C
6. Damage Multiplier (slider 1–100) — `HeroControl.GetFinalBasic/SkillDamage`
7. Attack Speed (slider 1–100) — `HeroControl.SetAttackSpeed` @0x1DF7248

**INFINITE RESOURCES**
8. Free Shopping — `MenuShop.hGdt/hRdt` @0x1D74154/@0x1D741B0
9. Add Gold +100.000 (button) — `GameManager.AddGold` @0x1EB2ED4
10. Add Ruby +1.000 (button) — `GameManager.AddRuby` @0x1EB2F2C
11. Level Up (button) — `GameManager.LevelUp` @0x1EB3158

**UNLOCK ALL CONTENT**
12. Unlock All Costumes — `GameManager.IsCostumeUnlocked` @0x1EBD358
13. Free Hero Purchase — `PartySelectionService.Purchase` @0x1D6A230

Bukti lengkap: `docs/02-kandidat-fitur.md` · Desain patch: `docs/03-patch-design.md`

## Build

CI GitHub Actions: `.github/workflows/build.yml` (JDK 17, Gradle 7.6.4, AGP 7.4.2,
`./gradlew assembleRelease --stacktrace`, `workflow_dispatch` aktif).
Job kedua mengambil base APK dari release `base-apk`, menyisipkan
`lib/arm64-v8a/libhexamods.so`, `zipalign -p 4`, `apksigner` (keystore dibuat di CI),
lalu upload artifact **`hexamods-apk`**. Artifact **`hexamods-standalone`** = APK mod lengkap.

```bash
gh workflow run build.yml
gh run watch            # status
```

## Instalasi

1. Download artifact `hexamods-standalone` (Actions → run hijau) → install.
2. Beri izin "Display over other apps" → buka **Hexa Mods** → game diluncurkan, menu muncul.
3. `hexamods-apk` = base game + lib mod (zipalign+signed) untuk pipeline merge lanjutan.

## Dokumentasi

| File | Isi |
|---|---|
| `docs/00-audit.md` | Audit repo (GATE 0) |
| `docs/01-index.md` / `01-index.json` | Indeks utuh dump (GATE 1) |
| `docs/02-kandidat-fitur.md` | Seleksi fitur + bukti (GATE 2) |
| `docs/03-patch-design.md` | Desain patch (GATE 3) |
| `docs/04-qa.md` | Skrip QA manual per device |
| `docs/05-report.md` | Laporan akhir + risiko |
