# 01 — INDEKS DUMP (GATE 1)

Sumber: `dump_il2cpp.cs` (primer) + `dump_unity.cs` (cross-check). Keduanya diproses **utuh**
oleh `tools/index_dump.py` (259.338 baris, tanpa sampling) → `docs/01-index.json`.

## Ringkasan

| Metrik | Nilai |
|---|---|
| Kelas terparse | 9233 |
| Method ber-RVA | 56812 |
| Field ber-offset | 3859 |
| Cross-check RVA antar dump | 56.812 method, **0 mismatch** |
| Format offset | `// RVA: 0x… Offset: 0x…` — RVA == file offset (FRIDA dumper) |

Catatan penting:

- `script.json` / `il2cpp.h` / `stringliteral.json` **tidak tersedia** di repo. Cross-check kedua =
  `dump_unity.cs`; layout struct = offset field langsung di dump.
- Banyak kelas game dump-nya tanpa field (`HeroHealth`, `DamageRequest`, `DamageResult`) → desain
  patch berbasis **HOOK fungsi**, bukan tulis field (aturan GATE 3).
- Stat memakai `ObscuredInt/ObscuredFloat` (ACTk anti-cheat) — getter ber-return struct tidak di-hook;
  hanya method ber-return `void/float/bool/int` murni yang dipakai.

### Area: STAT PEMAIN & HEALTH

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| HeroHealth | `void Update()` | 0x1DFF100 | 61413 | stat pemain |
| HeroHealth | `void InitHealth()` | 0x1DFF150 | 61416 | stat pemain |
| HeroHealth | `void RestoreHp(float p0, bool p1)` | 0x1DFFF6C | 61425 | stat pemain |
| HeroHealth | `void RestoreHp(float p0, bool p1, bool p2)` | 0x1DFFF74 | 61428 | stat pemain |
| HeroHealth | `void RestoreHpPercent(float p0, bool p1)` | 0x1DFE17C | 61431 | stat pemain |
| HeroHealth | `void RestoreHpPercent(float p0, bool p1, bool p2)` | 0x1E002E0 | 61434 | stat pemain |
| HeroHealth | `void TakeDamage(Transform p0, DamageRequest p1, out DamageResult p2)` | 0x1E009B4 | 61455 | stat pemain |
| HeroHealth | `void Die()` | 0x1E01AB4 | 61485 | stat pemain |
| HeroHealth | `void SilentDie()` | 0x1E02964 | 61497 | stat pemain |
| HeroHealth | `void TakeDebuffDamage(DamageRequest p0)` | 0x1E04048 | 61590 | stat pemain |
| HeroHealth | `void TakePureDamage(float p0)` | 0x1E04A70 | 61599 | stat pemain |
| HeroHealth | `void TakePercentageDamage(float p0)` | 0x1E04B94 | 61602 | stat pemain |
| HeroHealth | `bool IsDead()` | 0x1E04F28 | 61689 | stat pemain |
| HeroStatus | `bool get_IsDead()` | 0x1E14540 | 10872 | stat pemain (Obscured) |
| HeroStatus | `ObscuredInt get_Level()` | 0x1E15138 | 10890 | stat pemain (Obscured) |
| HeroStatus | `ObscuredInt get_Exp()` | 0x1E151D0 | 10893 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_HpPercent()` | 0x1E15290 | 10902 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_CurrentHp()` | 0x1E14690 | 10905 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_FinalAttackSpeed()` | 0x1E15528 | 10914 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_FinalMoveSpeed()` | 0x1E1565C | 10917 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_FinalBasicAtkDamage()` | 0x1E15804 | 10923 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_FinalSkillAtkDamage()` | 0x1E15904 | 10926 | stat pemain (Obscured) |
| HeroStatus | `ObscuredFloat get_FinalMaxHP()` | 0x1E149F8 | 10944 | stat pemain (Obscured) |
| HeroStatus | `void Update()` | 0x1E16D60 | 10995 | stat pemain (Obscured) |
| HeroStatus | `void CalculateHeroAttributes()` | 0x1E17798 | 11010 | stat pemain (Obscured) |
| HeroStatus | `void AddManaValue(float p0)` | 0x1E1964C | 11028 | stat pemain (Obscured) |
| HeroStatus | `void AddManaValue(float p0, bool p1)` | 0x1E19958 | 11031 | stat pemain (Obscured) |
| HeroStatus | `void AddManaValue(float p0, bool p1, bool p2, bool p3, bool p4)` | 0x1E19660 | 11034 | stat pemain (Obscured) |
| HeroStatus | `void DrainMana(float p0)` | 0x1E19B4C | 11055 | stat pemain (Obscured) |
| HeroControl | `void InitAttackSpeed()` | 0x1DF70C8 | 10051 | stat pemain |
| HeroControl | `void SetAttackSpeed(float p0)` | 0x1DF7248 | 10054 | stat pemain |
| HeroControl | `void ResetAttackSpeed()` | 0x1DEE514 | 10057 | stat pemain |
| HeroControl | `void SetMoveSpeed(float p0)` | 0x1DF72E0 | 10060 | stat pemain |
| HeroControl | `void ResetMoveSpeed()` | 0x1DF7378 | 10063 | stat pemain |
| HeroControl | `void MovementUpdate()` | 0x1DE4F58 | 10078 | stat pemain |
| HeroControl | `void UpdateSkillsCooldown()` | 0x1DE54C4 | 10357 | stat pemain |
| HeroControl | `void DamageTaken(float p0, Transform p1)` | 0x1DFAFA8 | 10468 | stat pemain |
| HeroControl | `float GetFinalSkillDamage()` | 0x1DFBA5C | 10531 | stat pemain |
| HeroControl | `float GetFinalBasicDamage()` | 0x1DFBBC8 | 10534 | stat pemain |

### Area: STAT MUSUH & AI

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| EnemyHealth | `float get_Armor()` | 0x1D26608 | 51689 | stat musuh |
| EnemyHealth | `float get_HP()` | 0x1D266B0 | 51695 | stat musuh |
| EnemyHealth | `float get_MaxHP()` | 0x1D266B8 | 51698 | stat musuh |
| EnemyHealth | `void Update()` | 0x1D26C70 | 51722 | stat musuh |
| EnemyHealth | `void ForceHealth(float p0)` | 0x1D275D0 | 51752 | stat musuh |
| EnemyHealth | `void SetHP(float p0, float p1)` | 0x1D2763C | 51755 | stat musuh |
| EnemyHealth | `void SetHP(float p0, float p1, float p2)` | 0x1D27648 | 51758 | stat musuh |
| EnemyHealth | `void Heal(float p0, bool p1)` | 0x1D276E4 | 51761 | stat musuh |
| EnemyHealth | `void TakeDamage(Transform p0, DamageRequest p1, out DamageResult p2)` | 0x1D27728 | 51776 | stat musuh |
| EnemyHealth | `void Die()` | 0x1D28550 | 51791 | stat musuh |
| EnemyHealth | `void ProceedDie(bool p0)` | 0x1D28940 | 51794 | stat musuh |
| EnemyHealth | `void CheckHealthBreach()` | 0x1D286C0 | 51803 | stat musuh |
| EnemyHealth | `float HpPercent()` | 0x1D27714 | 51815 | stat musuh |
| EnemyHealth | `bool IsSuperArmor()` | 0x1D28FF0 | 51821 | stat musuh |
| EnemyHealth | `void SetInvincible(bool p0)` | 0x1D292EC | 51836 | stat musuh |
| EnemyAI | `float get_FinalAnimationSpeed()` | 0x1D1FC60 | 1294 | gerak musuh |
| EnemyAI | `void OnEnable()` | 0x1D1FCB8 | 1297 | gerak musuh |
| EnemyAI | `void OnDisable()` | 0x1D1FCC4 | 1300 | gerak musuh |
| EnemyAI | `void Start()` | 0x1D200D4 | 1309 | gerak musuh |
| EnemyAI | `void Init()` | 0x1D200D8 | 1312 | gerak musuh |
| EnemyAI | `void MovementOverState(GameState p0)` | 0x1D203D8 | 1324 | gerak musuh |
| EnemyAI | `void EnableMove()` | 0x1D204B8 | 1327 | gerak musuh |
| EnemyAI | `void DisableMove()` | 0x1D204F0 | 1330 | gerak musuh |
| EnemyAI | `void StopMove()` | 0x1D207C8 | 1345 | gerak musuh |
| EnemyAI | `void EnableSpeed()` | 0x1D20864 | 1348 | gerak musuh |
| EnemyAI | `IEnumerator<float> SetNewDestination()` | 0x1D20334 | 1387 | gerak musuh |
| EnemyAI | `void CheckTarget()` | 0x1D2135C | 1396 | gerak musuh |

### Area: PERHITUNGAN DAMAGE

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| HeroControl | `void DamageTaken(float p0, Transform p1)` | 0x1DFAFA8 | 10468 | damage hero |
| HeroControl | `void UseBoostedBasicAttack()` | 0x1DFBA10 | 10495 | damage hero |
| HeroControl | `float GetFinalSkillDamage()` | 0x1DFBA5C | 10531 | damage hero |
| HeroControl | `float GetFinalBasicDamage()` | 0x1DFBBC8 | 10534 | damage hero |
| HeroControl | `void UniqueAttackProcs(Vector3 p0)` | 0x1DE3FB4 | 10546 | damage hero |
| HeroControl | `void UniqueAttackProcs(Vector3 p0, float p1)` | 0x1DFBCD4 | 10549 | damage hero |
| EnemyHealth | `void TakeDebuffDamage(DamageRequest p0)` | 0x1D29E80 | 51860 | damage musuh |
| EnemyHealth | `void TakeDebuffDamage(DamageRequest p0, out float p1)` | 0x1D29E94 | 51863 | damage musuh |
| EnemyHealth | `void TakeDebuffDamagePercentage(DamageRequest p0)` | 0x1D2A1F0 | 51866 | damage musuh |
| EnemyHealth | `void PopupDamage(Transform p0, DamageRequest p1)` | 0x1D2837C | 51878 | damage musuh |
| EnemyHealth | `void Detonate_Bleed(DamageRequest p0)` | 0x1D2A838 | 51899 | damage musuh |
| EnemyHealth | `void FrostbiteTrigger(float p0)` | 0x1D2A93C | 51902 | damage musuh |
| EnemyHealth | `void SoulCurseTrigger(float p0)` | 0x1D2A9E4 | 51905 | damage musuh |
| HeroHealth | `bool AutoEvasionSuccess()` | 0x1E0159C | 61503 | damage hero |
| HeroHealth | `bool AutoEvasionSuccess(bool p0)` | 0x1E014B0 | 61506 | damage hero |
| HeroHealth | `bool PhysicalResistanceProc(Transform p0)` | 0x1E01680 | 61545 | damage hero |
| HeroHealth | `void TakeDebuffDamage(DamageRequest p0)` | 0x1E04048 | 61590 | damage hero |
| HeroHealth | `void TakeDebuffDamagePercentage(DamageRequest p0)` | 0x1E04420 | 61596 | damage hero |
| HeroHealth | `void TakePureDamage(float p0)` | 0x1E04A70 | 61599 | damage hero |
| HeroHealth | `void TakePercentageDamage(float p0)` | 0x1E04B94 | 61602 | damage hero |

### Area: BATTLE FLOW

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| GameManager | `void GainExpGold(int p0, float p1, float p2, out int p3, out int p4)` | 0x1EA6F48 | 33870 | battle flow |
| GameManager | `void NotifyLevelUp(string p0, string p1, bool p2, bool p3)` | 0x1EA75DC | 33876 | battle flow |
| GameManager | `void SetGameOver()` | 0x1EAE1B0 | 34107 | battle flow |
| GameManager | `bool IsGameOver()` | 0x1EAE22C | 34110 | battle flow |
| GameManager | `void ShowGameOverScreen()` | 0x1EAE380 | 34119 | battle flow |
| GameManager | `void ProceedGameOver()` | 0x1EAE5AC | 34125 | battle flow |
| GameManager | `void LevelUp()` | 0x1EB3158 | 34416 | battle flow |
| InstanceBattleHandler | `void StageCleared()` | 0x1F87428 | 15914 | battle flow |
| InstanceBattleHandler | `IEnumerator<float> StageClearSeq()` | 0x1F875B0 | 15917 | battle flow |
| TrialManager | `void StageCleared()` | 0x222A150 | 35053 | battle flow |
| TrialManager | `void ShowStageClearScreen()` | 0x222A66C | 35056 | battle flow |
| SpecialInstanceBattle | `void StageCleared()` | 0x1E5BD2C | 57108 | battle flow |
| SpecialInstanceBattle | `IEnumerator<float> StageClearSeq()` | 0x1E5BDB4 | 57111 | battle flow |

### Area: SKILL & COOLDOWN

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| EC2HeroSkill | `float ManaCost(float p0)` | 0x1CC5D4C | 54997 | skill/cooldown |
| EC2HeroSkill | `float ApplyCooldown(float p0)` | 0x1CC5D70 | 55000 | skill/cooldown |
| EC2HeroSkill | `float GetFinalCooldown(float p0)` | 0x1CC5D94 | 55003 | skill/cooldown |
| EC2HeroSkill | `string EX_Skill(int p0, float p1, bool p2)` | 0x1CC5E88 | 55009 | skill/cooldown |
| HeroControl | `void UpdateSkillTimer()` | 0x1DE5E10 | 10276 | skill/cooldown |
| HeroControl | `void RefreshAllSkillCooldown()` | 0x1DFA1D0 | 10342 | skill/cooldown |
| HeroControl | `void ReduceAllSkillsCooldown(float p0)` | 0x1DE7BE4 | 10348 | skill/cooldown |
| HeroControl | `void ReduceSkillCooldown(int p0, float p1)` | 0x1DFA21C | 10351 | skill/cooldown |
| HeroControl | `void UpdateSkillsCooldown()` | 0x1DE54C4 | 10357 | skill/cooldown |
| HeroControl | `void UpdateEvasionCooldown()` | 0x1DE5480 | 10360 | skill/cooldown |
| HeroSkillButton | `void Start()` | 0x1D81F70 | 11258 | skill/cooldown |
| HeroSkillButton | `void Init()` | 0x1D81F80 | 11261 | skill/cooldown |
| HeroSkillButton | `void Update()` | 0x1D8226C | 11264 | skill/cooldown |
| HeroSkillButton | `void Notify()` | 0x1D82544 | 11267 | skill/cooldown |
| HeroSkillButton | `void SetObserve(EC2HeroSkill p0)` | 0x1D825CC | 11270 | skill/cooldown |
| HeroSkillButton | `string MobileIconAddress(EC2HeroSkill p0)` | 0x1D82728 | 11273 | skill/cooldown |
| HeroSkillButton | `float ManaUsage()` | 0x1D824E4 | 11276 | skill/cooldown |
| HeroSkillButton | `void .ctor()` | 0x1D828EC | 11279 | skill/cooldown |

### Area: CURRENCY & SHOP

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| GameManager | `void AddToPurchaseList(string p0)` | 0x1EAE824 | 34143 | currency |
| GameManager | `void AddAllItem()` | 0x1EB20A8 | 34350 | currency |
| GameManager | `void AddItem(string p0, string p1)` | 0x1EB2250 | 34353 | currency |
| GameManager | `void AddGold(string p0)` | 0x1EB2ED4 | 34398 | currency |
| GameManager | `void AddRuby(string p0)` | 0x1EB2F2C | 34401 | currency |
| GameManager | `void GetBulkRewards(List<Reward> p0, bool p1, IncomeType p2)` | 0x1EB5720 | 34761 | currency |
| GameManager | `bool GetReward(Reward p0, IncomeType p1)` | 0x1EBA6E0 | 34764 | currency |
| GameManager | `bool GetReward(Reward p0, bool p1, IncomeType p2)` | 0x1EA65FC | 34767 | currency |
| GameManager | `bool GetReward(Reward p0, bool p1, bool p2, IncomeType p3)` | 0x1EBA6F4 | 34770 | currency |
| GameManager | `bool GetReward(Reward p0, bool p1, bool p2, IncomeType p3, bool p4)` | 0x1EBA6FC | 34773 | currency |
| GlobalUserData | `User GetUserData()` | 0x1F7D300 | 26175 | currency |
| GlobalUserData | `void AddEXPReputation(int p0)` | 0x1F7FBA4 | 26286 | currency |
| GlobalUserData | `void NotifyCurrencyBalances()` | 0x1F80778 | 26331 | currency |
| GlobalUserData | `void NotifyBalance(Action<int> p0, int p1)` | 0x1F80A6C | 26334 | currency |
| GlobalUserData | `void NotifyRubyBalance()` | 0x1F80840 | 26337 | currency |
| MenuShop | `void OpenShop(string p0, ItemForSale[] p1)` | 0x1D73C58 | 14493 | shop |
| MenuShop | `void SelectOffer(int p0)` | 0x1D73FD4 | 14496 | shop |
| MenuShop | `bool hGdt(int p0)` | 0x1D74154 | 14505 | shop |
| MenuShop | `bool hRdt(int p0)` | 0x1D741B0 | 14508 | shop |
| MenuShop | `void Confirm()` | 0x1D7420C | 14511 | shop |
| MenuShop | `bool AddPurchasedItems(Item p0, int p1)` | 0x1D747F4 | 14514 | shop |
| MenuShop | `int GetMaxQuantity(ItemForSale p0)` | 0x1D7473C | 14517 | shop |
| MenuShop | `void ProceedBuy()` | 0x1D74B80 | 14520 | shop |

### Area: INVENTORY

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| Inventory | `bool TryGetContainer(InventoryType p0, out Container p1)` | 0x1D44508 | 27388 | inventory |
| Inventory | `Container GetContainer(InventoryType p0)` | 0x1D44638 | 27394 | inventory |
| Inventory | `bool AddItem(string p0, int p1, ItemInstance p2)` | 0x1D446B0 | 27403 | inventory |
| Inventory | `bool AddItem(string p0, int p1, ItemInstance p2, bool p3)` | 0x1D446BC | 27406 | inventory |
| Inventory | `bool AddItem(string p0, int p1, ItemInstance p2, bool p3, bool p4)` | 0x1D446C4 | 27409 | inventory |
| Inventory | `List<Item> ListCostumesByType(CostumeSlot p0, Hero p1)` | 0x1D464A8 | 27493 | inventory |
| Inventory | `List<Item> ListUnlockedWeapons(CostumeSlot p0, Hero p1)` | 0x1D46760 | 27502 | inventory |
| Inventory | `List<Item> GetAllRunes()` | 0x1D46880 | 27505 | inventory |
| Inventory | `Item[] GetAllMats()` | 0x1D46AB0 | 27508 | inventory |
| Inventory | `Item[] GetAllEqs()` | 0x1D46AB8 | 27511 | inventory |
| GameManager | `void AddAllItem()` | 0x1EB20A8 | 34350 | inventory |
| GameManager | `void AddItem(string p0, string p1)` | 0x1EB2250 | 34353 | inventory |
| GameManager | `bool CanBuyRunePack()` | 0x1EB2520 | 34362 | inventory |
| GameManager | `bool CanBuySoulPack()` | 0x1EB2528 | 34365 | inventory |
| GameManager | `bool CanBuyEXPPack()` | 0x1EB2530 | 34368 | inventory |
| GameManager | `bool CanBuyReforgePack()` | 0x1EB2538 | 34371 | inventory |
| User | `void AddEventItem(Item p0, int p1)` | 0x1F85E18 | 78463 | inventory |
| User | `void AddEventItem(string p0, int p1)` | 0x1F85E2C | 78466 | inventory |
| User | `int GetEventItemProgression(Item p0)` | 0x1F85F74 | 78469 | inventory |
| User | `int GetEventItemProgression(string p0)` | 0x1F85F88 | 78472 | inventory |
| User | `void AddAcquiredItem(Item p0)` | 0x1F86318 | 78496 | inventory |
| User | `void AddAcquiredRecipe(Recipe p0)` | 0x1F86490 | 78502 | inventory |

### Area: SKIN / OUTFIT

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| GameManager | `void ResetCostume()` | 0x1EB0C10 | 34287 | skin/outfit |
| GameManager | `bool HasAltCostumePass()` | 0x1EB86C8 | 34674 | skin/outfit |
| GameManager | `bool IsCostumeUnlocked(Item p0)` | 0x1EBD358 | 34851 | skin/outfit |
| HeroLoadoutController | `bool get_Costume()` | 0x1FF46FC | 7048 | skin/outfit |
| HeroLoadoutController | `bool OwnedCostume(ItemInstance p0)` | 0x1FF6A2C | 7102 | skin/outfit |
| HeroLoadoutController | `bool EquipCostume()` | 0x1FF7258 | 7120 | skin/outfit |
| PurchaseCurrencyService | `void BuyCostume(string p0, int p1, int p2, Action p3, Action<string> p4)` | 0x2069790 | 54382 | skin/outfit |
| CostumeChanger | `void CostumeDisableObject(SkinnedCostume p0, bool p1)` | 0x1F62248 | 49203 | skin/outfit |
| CostumeChanger | `void DisableCostumeSlot(int p0)` | 0x1F627BC | 49209 | skin/outfit |
| CostumeChanger | `void SetCostumeInCombat(bool p0)` | 0x1F635F8 | 49245 | skin/outfit |

### Area: UNLOCK GATE

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| PartySelectionService | `bool Purchase(HeroReference p0)` | 0x1D6A230 | 57930 | unlock hero |
| PartySelectionManager | `void AskPurchase(Hero p0)` | 0x1F11C74 | 50997 | unlock hero |
| PartySelectionManager | `void ConfirmPurchase()` | 0x1F11E80 | 51000 | unlock hero |
| GameManager | `void add_OnHeroUnlocked(Action<Hero> p0)` | 0x1EB129C | 34311 | unlock hero |
| GameManager | `void remove_OnHeroUnlocked(Action<Hero> p0)` | 0x1EB1390 | 34314 | unlock hero |

### Area: SAVE

| Class | Method | RVA | Line dump.cs | Catatan |
|---|---|---|---|---|
| HeroSaveData | `void SetCostumeData()` | 0x1E0D0EC | 54739 | save |
| HeroSaveData | `void SetCostumeSlot(int p0)` | 0x1E0DA48 | 54742 | save |
| HeroSaveData | `string SetDefaultCostume(int p0)` | 0x1E0DB34 | 54754 | save |
| HeroSaveData | `HeroCostumeSetEffect GetCostumeSetEffect(out HeroAttributes p0)` | 0x1E0F420 | 54772 | save |
| GlobalUserData | `void SaveUserHero(string p0, string[] p1, string p2)` | 0x1F7A91C | 26106 | save |
| GlobalUserData | `void ResetUserData(int p0)` | 0x1F7DE48 | 26184 | save |
| GlobalUserData | `void CaptureAdditionalProgress(CloudData p0)` | 0x1F837AC | 26418 | save |
| GlobalUserData | `void RestoreAdditionalProgress(CloudData p0)` | 0x1F81CB4 | 26433 | save |
| AutoSaveLoad | `void Start()` | 0x209D61C | 34965 | save |
| AutoSaveLoad | `void OnEnable()` | 0x209D85C | 34968 | save |
| AutoSaveLoad | `void OnDisable()` | 0x209D928 | 34971 | save |
| AutoSaveLoad | `bool OnWantsToQuit()` | 0x209D9CC | 34974 | save |
| AutoSaveLoad | `void CheckSaveOnQuit()` | 0x209D9E0 | 34977 | save |
| AutoSaveLoad | `void OnApplicationPause(bool p0)` | 0x209DBC4 | 34980 | save |
| AutoSaveLoad | `void OnApplicationFocus(bool p0)` | 0x209DC54 | 34983 | save |
| AutoSaveLoad | `bool CanSaveInThisScene()` | 0x209DA68 | 34986 | save |
| AutoSaveLoad | `void Restart(string p0)` | 0x209DD48 | 34989 | save |
| AutoSaveLoad | `void .ctor()` | 0x209DE9C | 34992 | save |

**Total method game terverifikasi pada tabel area: 195** (ambang GATE 1: ≥ 60) — LULUS.

Method dengan slot/interface: `HeroHealth.TakeDamage` Slot 11 (impl interface `IDamageable`),
`GetFinalBasicDamage` Slot 51, `GetFinalSkillDamage` Slot 50 — hook tetap valid karena tidak ada
subclass override (`grep ': HeroHealth'` & 'override void TakeDamage' = 0 hasil).