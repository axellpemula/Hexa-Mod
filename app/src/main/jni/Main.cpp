#include <list>
#include <vector>
#include <string.h>
#include <pthread.h>
#include <thread>
#include <cstring>
#include <jni.h>
#include <unistd.h>
#include <fstream>
#include <iostream>
#include <dlfcn.h>
#include <cstdlib>
#include "Includes/Logger.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.h"
#include "KittyMemory/MemoryPatch.h"
#include "Menu/Setup.h"

//Target lib here
#define targetLibName OBFUSCATE("libil2cpp.so")

#include "Includes/Macros.h"

// ============================================================================
// Hexa Mods — Epic Conquest 2 v3.2.3 (arm64-v8a)
// Semua offset diverifikasi manual dari dump_il2cpp.cs + cross-check dump_unity.cs.
// Bukti per target: docs/02-kandidat-fitur.md, docs/03-patch-design.md
// Indeks fitur berurutan mulai 0 (kategori tidak dihitung — konvensi template).
// ============================================================================

// ---- Feature flags (default OFF / netral) ----
static bool feat_GodMode = false;      // case 0
static bool feat_OHK = false;          // case 1
static bool feat_FreezeEnemy = false;  // case 2
static bool feat_NoCD = false;         // case 3
static bool feat_NoMPCost = false;     // case 4
static bool feat_InfiniteMP = false;   // case 5
static float mult_Damage = 1.0f;       // case 6 (slider; netral = 1.0)
static float mult_AtkSpeed = 1.0f;     // case 7 (slider; netral = 1.0)
static bool feat_FreeShop = false;     // case 8
static bool feat_UnlockCostume = false;// case 12
static bool feat_FreeHero = false;     // case 13

// ---- Captured instances ----
static void *g_GM = NULL;          // GameManager.instance (Awake @0x1E99D70)
static void *g_HeroControl = NULL; // HeroControl (MovementUpdate @0x1DE4F58)

// ---- Function pointers dari dump (panggil API milik game sendiri) ----
// Hexa: HeroHealth.RestoreHp @0x1DFFF6C (dump.cs:61425)
static void (*p_HeroHealth_RestoreHp)(void *instance, float amount, bool flag) = NULL;
// Hexa: EnemyHealth.ForceHealth @0x1D275D0 (dump.cs:51752)
static void (*p_EnemyHealth_ForceHealth)(void *instance, float hp) = NULL;
// Hexa: EnemyHealth.CheckHealthBreach @0x1D286C0 (dump.cs:51803)
static void (*p_EnemyHealth_CheckHealthBreach)(void *instance) = NULL;
// Hexa: GameManager.AddGold(string) @0x1EB2ED4 (dump.cs:34398)
static void (*p_GameManager_AddGold)(void *instance, void *amountStr) = NULL;
// Hexa: GameManager.AddRuby(string) @0x1EB2F2C (dump.cs:34401)
static void (*p_GameManager_AddRuby)(void *instance, void *amountStr) = NULL;
// Hexa: GameManager.LevelUp() @0x1EB3158 (dump.cs:34416)
static void (*p_GameManager_LevelUp)(void *instance) = NULL;
// Hexa: HeroControl.SetAttackSpeed(float) @0x1DF7248 (dump.cs:10054)
static void (*p_HeroControl_SetAttackSpeed)(void *instance, float speed) = NULL;

// il2cpp_string_new — API publik libil2cpp.so (di-resolve via dlsym, bukan offset)
static void *(*p_il2cpp_string_new)(const char *text) = NULL;

// ============================================================================
// HOOKS — setiap hook memanggil orig (flow valid) kecuali guard yang sengaja
// memblok (Die/EnableMove/DrainMana/UpdateSkillsCooldown = void guard).
// ============================================================================

// Hexa: HeroHealth.TakeDamage @0x1E009B4 (dump.cs:61455)
// God Mode: panggil orig utuh (out DamageResult tetap valid), lalu heal penuh.
static void (*old_HeroHealth_TakeDamage)(void *instance, void *source, void *request, void *result);
static void HeroHealth_TakeDamage_hook(void *instance, void *source, void *request, void *result) {
    old_HeroHealth_TakeDamage(instance, source, request, result);
    if (instance != NULL && feat_GodMode && p_HeroHealth_RestoreHp != NULL) {
        p_HeroHealth_RestoreHp(instance, 99999999.0f, false); // clamp ke maxHP oleh game
    }
}

// Hexa: HeroHealth.Die @0x1E01AB4 (dump.cs:61485) — void guard, mati diblok saat God Mode
static void (*old_HeroHealth_Die)(void *instance);
static void HeroHealth_Die_hook(void *instance) {
    if (instance != NULL && feat_GodMode) return;
    old_HeroHealth_Die(instance);
}

// Hexa: HeroHealth.IsDead @0x1E04F28 (dump.cs:61689) — return bool primitif
static bool (*old_HeroHealth_IsDead)(void *instance);
static bool HeroHealth_IsDead_hook(void *instance) {
    if (instance != NULL && feat_GodMode) return false;
    return old_HeroHealth_IsDead(instance);
}

// Hexa: EnemyHealth.TakeDamage @0x1D27728 (dump.cs:51776) — One Hit Kill
static void (*old_EnemyHealth_TakeDamage)(void *instance, void *source, void *request, void *result);
static void EnemyHealth_TakeDamage_hook(void *instance, void *source, void *request, void *result) {
    old_EnemyHealth_TakeDamage(instance, source, request, result);
    if (instance != NULL && feat_OHK && p_EnemyHealth_ForceHealth != NULL) {
        p_EnemyHealth_ForceHealth(instance, 0.0f);
        if (p_EnemyHealth_CheckHealthBreach != NULL)
            p_EnemyHealth_CheckHealthBreach(instance);
    }
}

// Hexa: EnemyAI.get_FinalAnimationSpeed @0x1D1FC60 (dump.cs:1294) — Freeze Enemy (anim)
static float (*old_EnemyAI_get_FinalAnimationSpeed)(void *instance);
static float EnemyAI_get_FinalAnimationSpeed_hook(void *instance) {
    if (instance != NULL && feat_FreezeEnemy) return 0.0f;
    return old_EnemyAI_get_FinalAnimationSpeed(instance);
}

// Hexa: EnemyAI.EnableMove @0x1D204B8 (dump.cs:1327) — Freeze Enemy (gerak)
static void (*old_EnemyAI_EnableMove)(void *instance);
static void EnemyAI_EnableMove_hook(void *instance) {
    if (instance != NULL && feat_FreezeEnemy) return;
    old_EnemyAI_EnableMove(instance);
}

// Hexa: EC2HeroSkill.GetFinalCooldown @0x1CC5D94 (dump.cs:55003) — No Skill Cooldown
static float (*old_EC2HeroSkill_GetFinalCooldown)(void *instance, float cd);
static float EC2HeroSkill_GetFinalCooldown_hook(void *instance, float cd) {
    if (instance != NULL && feat_NoCD) return 0.0f;
    return old_EC2HeroSkill_GetFinalCooldown(instance, cd);
}

// Hexa: HeroControl.UpdateSkillsCooldown @0x1DE54C4 (dump.cs:10357) — tick CD berhenti
static void (*old_HeroControl_UpdateSkillsCooldown)(void *instance);
static void HeroControl_UpdateSkillsCooldown_hook(void *instance) {
    if (instance != NULL && feat_NoCD) return;
    old_HeroControl_UpdateSkillsCooldown(instance);
}

// Hexa: EC2HeroSkill.ManaCost @0x1CC5D4C (dump.cs:54997) — No Skill MP Cost
static float (*old_EC2HeroSkill_ManaCost)(void *instance, float cost);
static float EC2HeroSkill_ManaCost_hook(void *instance, float cost) {
    if (instance != NULL && feat_NoMPCost) return 0.0f;
    return old_EC2HeroSkill_ManaCost(instance, cost);
}

// Hexa: HeroStatus.DrainMana @0x1E19B4C (dump.cs:11055) — Infinite MP
static void (*old_HeroStatus_DrainMana)(void *instance, float amount);
static void HeroStatus_DrainMana_hook(void *instance, float amount) {
    if (instance != NULL && feat_InfiniteMP) return;
    old_HeroStatus_DrainMana(instance, amount);
}

// Hexa: HeroControl.GetFinalBasicDamage @0x1DFBBC8 (dump.cs:10534) — Damage Multiplier
static float (*old_HeroControl_GetFinalBasicDamage)(void *instance);
static float HeroControl_GetFinalBasicDamage_hook(void *instance) {
    float v = old_HeroControl_GetFinalBasicDamage(instance);
    if (instance != NULL && mult_Damage > 1.0f) v = v * mult_Damage;
    return v;
}

// Hexa: HeroControl.GetFinalSkillDamage @0x1DFBA5C (dump.cs:10531) — Damage Multiplier
static float (*old_HeroControl_GetFinalSkillDamage)(void *instance);
static float HeroControl_GetFinalSkillDamage_hook(void *instance) {
    float v = old_HeroControl_GetFinalSkillDamage(instance);
    if (instance != NULL && mult_Damage > 1.0f) v = v * mult_Damage;
    return v;
}

// Hexa: HeroControl.SetAttackSpeed @0x1DF7248 (dump.cs:10054) — Attack Speed multiplier
// + capture instance HeroControl (method milik game, dipanggil saat speed berubah)
static void (*old_HeroControl_SetAttackSpeed)(void *instance, float speed);
static void HeroControl_SetAttackSpeed_hook(void *instance, float speed) {
    if (instance != NULL) {
        g_HeroControl = instance;
        if (mult_AtkSpeed > 1.0f) speed = speed * mult_AtkSpeed;
    }
    old_HeroControl_SetAttackSpeed(instance, speed);
}

// Hexa: HeroControl.MovementUpdate @0x1DE4F58 (dump.cs:10078) — capture instance per frame
static void (*old_HeroControl_MovementUpdate)(void *instance);
static void HeroControl_MovementUpdate_hook(void *instance) {
    if (instance != NULL) g_HeroControl = instance;
    old_HeroControl_MovementUpdate(instance);
}

// Hexa: MenuShop.hGdt @0x1D74154 (dump.cs:14505) — Free Shopping (cek gold)
static bool (*old_MenuShop_hGdt)(void *instance, int amount);
static bool MenuShop_hGdt_hook(void *instance, int amount) {
    if (instance != NULL && feat_FreeShop) return true;
    return old_MenuShop_hGdt(instance, amount);
}

// Hexa: MenuShop.hRdt @0x1D741B0 (dump.cs:14508) — Free Shopping (cek ruby)
static bool (*old_MenuShop_hRdt)(void *instance, int amount);
static bool MenuShop_hRdt_hook(void *instance, int amount) {
    if (instance != NULL && feat_FreeShop) return true;
    return old_MenuShop_hRdt(instance, amount);
}

// Hexa: GameManager.Awake @0x1E99D70 (dump.cs:33381) — capture singleton
static void (*old_GameManager_Awake)(void *instance);
static void GameManager_Awake_hook(void *instance) {
    if (instance != NULL) g_GM = instance;
    old_GameManager_Awake(instance);
}

// Hexa: GameManager.IsCostumeUnlocked @0x1EBD358 (dump.cs:34851) — Unlock All Costumes
static bool (*old_GameManager_IsCostumeUnlocked)(void *instance, void *item);
static bool GameManager_IsCostumeUnlocked_hook(void *instance, void *item) {
    if (instance != NULL && feat_UnlockCostume) return true;
    return old_GameManager_IsCostumeUnlocked(instance, item);
}

// Hexa: HeroLoadoutController.OwnedCostume @0x1FF6A2C (dump.cs:7102) — Unlock All Costumes
static bool (*old_HeroLoadoutController_OwnedCostume)(void *instance, void *itemInstance);
static bool HeroLoadoutController_OwnedCostume_hook(void *instance, void *itemInstance) {
    if (instance != NULL && feat_UnlockCostume) return true;
    return old_HeroLoadoutController_OwnedCostume(instance, itemInstance);
}

// Hexa: PartySelectionService.Purchase @0x1D6A230 (dump.cs:57930) — Free Hero Purchase
static bool (*old_PartySelectionService_Purchase)(void *instance, void *heroRef);
static bool PartySelectionService_Purchase_hook(void *instance, void *heroRef) {
    if (instance != NULL && feat_FreeHero) return true;
    return old_PartySelectionService_Purchase(instance, heroRef);
}

// we will run our hacks in a new thread so our while loop doesn't block process main thread
void *hack_thread(void *) {
    LOGI(OBFUSCATE("pthread created"));

    //Check if target lib is loaded
    do {
        sleep(1);
    } while (!isLibraryLoaded(targetLibName));

    LOGI(OBFUSCATE("%s has been loaded"), (const char *) targetLibName);

#if defined(__aarch64__)

    // Resolve API publik runtime IL2CPP (bukan offset game)
    p_il2cpp_string_new = (void *(*)(const char *)) dlsym(dlopen("libil2cpp.so", RTLD_NOW), OBFUSCATE("il2cpp_string_new"));

    // ---- Pemanggil fungsi game (offset terverifikasi dump) ----
    // Hexa: HeroHealth.RestoreHp @0x1DFFF6C (dump.cs:61425)
    p_HeroHealth_RestoreHp = (void (*)(void *, float, bool)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1DFFF6C")));
    // Hexa: EnemyHealth.ForceHealth @0x1D275D0 (dump.cs:51752)
    p_EnemyHealth_ForceHealth = (void (*)(void *, float)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1D275D0")));
    // Hexa: EnemyHealth.CheckHealthBreach @0x1D286C0 (dump.cs:51803)
    p_EnemyHealth_CheckHealthBreach = (void (*)(void *)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1D286C0")));
    // Hexa: GameManager.AddGold @0x1EB2ED4 (dump.cs:34398)
    p_GameManager_AddGold = (void (*)(void *, void *)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1EB2ED4")));
    // Hexa: GameManager.AddRuby @0x1EB2F2C (dump.cs:34401)
    p_GameManager_AddRuby = (void (*)(void *, void *)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1EB2F2C")));
    // Hexa: GameManager.LevelUp @0x1EB3158 (dump.cs:34416)
    p_GameManager_LevelUp = (void (*)(void *)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1EB3158")));
    // Hexa: HeroControl.SetAttackSpeed @0x1DF7248 (dump.cs:10054)
    p_HeroControl_SetAttackSpeed = (void (*)(void *, float)) getAbsoluteAddress(targetLibName, string2Offset(OBFUSCATE("0x1DF7248")));

    // ---- Inline hooks (And64InlineHook) ----
    // Hexa: GameManager.Awake @0x1E99D70 — capture singleton (dump.cs:33381)
    HOOK_LIB("libil2cpp.so", "0x1E99D70", GameManager_Awake_hook, old_GameManager_Awake);
    // Hexa: HeroControl.MovementUpdate @0x1DE4F58 — capture instance (dump.cs:10078)
    HOOK_LIB("libil2cpp.so", "0x1DE4F58", HeroControl_MovementUpdate_hook, old_HeroControl_MovementUpdate);
    // Hexa: HeroControl.SetAttackSpeed @0x1DF7248 (dump.cs:10054)
    HOOK_LIB("libil2cpp.so", "0x1DF7248", HeroControl_SetAttackSpeed_hook, old_HeroControl_SetAttackSpeed);
    // Hexa: HeroControl.GetFinalBasicDamage @0x1DFBBC8 (dump.cs:10534)
    HOOK_LIB("libil2cpp.so", "0x1DFBBC8", HeroControl_GetFinalBasicDamage_hook, old_HeroControl_GetFinalBasicDamage);
    // Hexa: HeroControl.GetFinalSkillDamage @0x1DFBA5C (dump.cs:10531)
    HOOK_LIB("libil2cpp.so", "0x1DFBA5C", HeroControl_GetFinalSkillDamage_hook, old_HeroControl_GetFinalSkillDamage);
    // Hexa: HeroHealth.TakeDamage @0x1E009B4 (dump.cs:61455)
    HOOK_LIB("libil2cpp.so", "0x1E009B4", HeroHealth_TakeDamage_hook, old_HeroHealth_TakeDamage);
    // Hexa: HeroHealth.Die @0x1E01AB4 (dump.cs:61485)
    HOOK_LIB("libil2cpp.so", "0x1E01AB4", HeroHealth_Die_hook, old_HeroHealth_Die);
    // Hexa: HeroHealth.IsDead @0x1E04F28 (dump.cs:61689)
    HOOK_LIB("libil2cpp.so", "0x1E04F28", HeroHealth_IsDead_hook, old_HeroHealth_IsDead);
    // Hexa: EnemyHealth.TakeDamage @0x1D27728 (dump.cs:51776)
    HOOK_LIB("libil2cpp.so", "0x1D27728", EnemyHealth_TakeDamage_hook, old_EnemyHealth_TakeDamage);
    // Hexa: EnemyAI.get_FinalAnimationSpeed @0x1D1FC60 (dump.cs:1294)
    HOOK_LIB("libil2cpp.so", "0x1D1FC60", EnemyAI_get_FinalAnimationSpeed_hook, old_EnemyAI_get_FinalAnimationSpeed);
    // Hexa: EnemyAI.EnableMove @0x1D204B8 (dump.cs:1327)
    HOOK_LIB("libil2cpp.so", "0x1D204B8", EnemyAI_EnableMove_hook, old_EnemyAI_EnableMove);
    // Hexa: EC2HeroSkill.GetFinalCooldown @0x1CC5D94 (dump.cs:55003)
    HOOK_LIB("libil2cpp.so", "0x1CC5D94", EC2HeroSkill_GetFinalCooldown_hook, old_EC2HeroSkill_GetFinalCooldown);
    // Hexa: EC2HeroSkill.ManaCost @0x1CC5D4C (dump.cs:54997)
    HOOK_LIB("libil2cpp.so", "0x1CC5D4C", EC2HeroSkill_ManaCost_hook, old_EC2HeroSkill_ManaCost);
    // Hexa: HeroControl.UpdateSkillsCooldown @0x1DE54C4 (dump.cs:10357)
    HOOK_LIB("libil2cpp.so", "0x1DE54C4", HeroControl_UpdateSkillsCooldown_hook, old_HeroControl_UpdateSkillsCooldown);
    // Hexa: HeroStatus.DrainMana @0x1E19B4C (dump.cs:11055)
    HOOK_LIB("libil2cpp.so", "0x1E19B4C", HeroStatus_DrainMana_hook, old_HeroStatus_DrainMana);
    // Hexa: MenuShop.hGdt @0x1D74154 (dump.cs:14505)
    HOOK_LIB("libil2cpp.so", "0x1D74154", MenuShop_hGdt_hook, old_MenuShop_hGdt);
    // Hexa: MenuShop.hRdt @0x1D741B0 (dump.cs:14508)
    HOOK_LIB("libil2cpp.so", "0x1D741B0", MenuShop_hRdt_hook, old_MenuShop_hRdt);
    // Hexa: GameManager.IsCostumeUnlocked @0x1EBD358 (dump.cs:34851)
    HOOK_LIB("libil2cpp.so", "0x1EBD358", GameManager_IsCostumeUnlocked_hook, old_GameManager_IsCostumeUnlocked);
    // Hexa: HeroLoadoutController.OwnedCostume @0x1FF6A2C (dump.cs:7102)
    HOOK_LIB("libil2cpp.so", "0x1FF6A2C", HeroLoadoutController_OwnedCostume_hook, old_HeroLoadoutController_OwnedCostume);
    // Hexa: PartySelectionService.Purchase @0x1D6A230 (dump.cs:57930)
    HOOK_LIB("libil2cpp.so", "0x1D6A230", PartySelectionService_Purchase_hook, old_PartySelectionService_Purchase);

    LOGI(OBFUSCATE("Hexa Mods: hooks installed"));

#else

    LOGI(OBFUSCATE("Done"));

#endif

    return NULL;
}

// Do not change or translate the first text unless you know what you are doing
// Assigning feature numbers is optional. Without it, it will automatically count for you, starting from 0
// Assigned feature numbers can be like any numbers 1,3,200,10... instead in order 0,1,2,3,4,5...
// ButtonLink, Category, RichTextView and RichWebView is not counted. They can't have feature number assigned
// Toggle, ButtonOnOff and Checkbox can be switched on by default, if you add True_. Example: CheckBox_True_The Check Box
// To learn HTML, go to this page: https://www.w3schools.com/

jobjectArray GetFeatureList(JNIEnv *env, jobject context) {
    jobjectArray ret;

    const char *features[] = {
            OBFUSCATE("Category_COMBAT & GAMEPLAY"), //Not counted
            OBFUSCATE("Toggle_God Mode"),// 0 case — Hexa: HeroHealth.TakeDamage @0x1E009B4
            OBFUSCATE("Toggle_One Hit Kill"),// 1 case — Hexa: EnemyHealth.TakeDamage @0x1D27728
            OBFUSCATE("Toggle_Freeze Enemy"),// 2 case — Hexa: EnemyAI @0x1D1FC60 + @0x1D204B8
            OBFUSCATE("Toggle_No Skill Cooldown"),// 3 case — Hexa: EC2HeroSkill.GetFinalCooldown @0x1CC5D94
            OBFUSCATE("Toggle_No Skill MP Cost"),// 4 case — Hexa: EC2HeroSkill.ManaCost @0x1CC5D4C
            OBFUSCATE("Toggle_Infinite MP"),// 5 case — Hexa: HeroStatus.DrainMana @0x1E19B4C
            OBFUSCATE("SeekBar_Damage Multiplier_1_100"),// 6 case — Hexa: HeroControl.GetFinalBasic/SkillDamage
            OBFUSCATE("SeekBar_Attack Speed_1_100"),// 7 case — Hexa: HeroControl.SetAttackSpeed @0x1DF7248
            OBFUSCATE("Category_INFINITE RESOURCES"), //Not counted
            OBFUSCATE("Toggle_Free Shopping"),// 8 case — Hexa: MenuShop.hGdt/hRdt @0x1D74154/@0x1D741B0
            OBFUSCATE("Button_Add Gold +100.000"),// 9 case — Hexa: GameManager.AddGold @0x1EB2ED4
            OBFUSCATE("Button_Add Ruby +1.000"),// 10 case — Hexa: GameManager.AddRuby @0x1EB2F2C
            OBFUSCATE("Button_Level Up"),// 11 case — Hexa: GameManager.LevelUp @0x1EB3158
            OBFUSCATE("Category_UNLOCK ALL CONTENT"), //Not counted
            OBFUSCATE("Toggle_Unlock All Costumes"),// 12 case — Hexa: GameManager.IsCostumeUnlocked @0x1EBD358
            OBFUSCATE("Toggle_Free Hero Purchase"),// 13 case — Hexa: PartySelectionService.Purchase @0x1D6A230
    };

    //Now you dont have to manually update the number everytime;
    int Total_Feature = (sizeof features / sizeof features[0]);
    ret = (jobjectArray)
            env->NewObjectArray(Total_Feature, env->FindClass(OBFUSCATE("java/lang/String")),
                                env->NewStringUTF(""));

    for (int i = 0; i < Total_Feature; i++)
        env->SetObjectArrayElement(ret, i, env->NewStringUTF(features[i]));

    return (ret);
}

void Changes(JNIEnv *env, jclass clazz, jobject obj,
                                        jint featNum, jstring featName, jint value,
                                        jboolean boolean, jstring str) {

    LOGD(OBFUSCATE("Feature name: %d - %s | Value: = %d | Bool: = %d | Text: = %s"), featNum,
         env->GetStringUTFChars(featName, 0), value,
         boolean, str != NULL ? env->GetStringUTFChars(str, 0) : "");

    //BE CAREFUL NOT TO ACCIDENTLY REMOVE break;

    switch (featNum) {
        case 0:
            // Hexa: God Mode — HeroHealth.TakeDamage @0x1E009B4
            feat_GodMode = boolean;
            Toast(env, obj, OBFUSCATE("Hexa Mods: God Mode changed"), ToastLength::LENGTH_SHORT);
            break;
        case 1:
            // Hexa: One Hit Kill — EnemyHealth.TakeDamage @0x1D27728
            feat_OHK = boolean;
            break;
        case 2:
            // Hexa: Freeze Enemy — EnemyAI @0x1D1FC60 + @0x1D204B8
            feat_FreezeEnemy = boolean;
            break;
        case 3:
            // Hexa: No Skill Cooldown — EC2HeroSkill.GetFinalCooldown @0x1CC5D94
            feat_NoCD = boolean;
            break;
        case 4:
            // Hexa: No Skill MP Cost — EC2HeroSkill.ManaCost @0x1CC5D4C
            feat_NoMPCost = boolean;
            break;
        case 5:
            // Hexa: Infinite MP — HeroStatus.DrainMana @0x1E19B4C
            feat_InfiniteMP = boolean;
            break;
        case 6:
            // Hexa: Damage Multiplier — HeroControl.GetFinalBasic/SkillDamage
            // guard: value 0 (belum ada pref tersimpan) diabaikan → tetap netral 1.0
            if (value >= 1) mult_Damage = value / 10.0f;
            break;
        case 7:
            // Hexa: Attack Speed — HeroControl.SetAttackSpeed @0x1DF7248
            if (value >= 1) {
                mult_AtkSpeed = value / 10.0f;
                if (g_HeroControl != NULL && p_HeroControl_SetAttackSpeed != NULL)
                    p_HeroControl_SetAttackSpeed(g_HeroControl, 1.0f * mult_AtkSpeed);
            }
            break;
        case 8:
            // Hexa: Free Shopping — MenuShop.hGdt/hRdt
            feat_FreeShop = boolean;
            break;
        case 9:
            // Hexa: Add Gold +100.000 — GameManager.AddGold @0x1EB2ED4 (tombol sekali jalan)
            if (g_GM != NULL && p_GameManager_AddGold != NULL && p_il2cpp_string_new != NULL) {
                p_GameManager_AddGold(g_GM, p_il2cpp_string_new("100000"));
                Toast(env, obj, OBFUSCATE("Hexa Mods: Gold +100.000"), ToastLength::LENGTH_SHORT);
            } else {
                Toast(env, obj, OBFUSCATE("Hexa Mods: Masuk ke dalam game dulu"), ToastLength::LENGTH_SHORT);
            }
            break;
        case 10:
            // Hexa: Add Ruby +1.000 — GameManager.AddRuby @0x1EB2F2C (tombol sekali jalan)
            if (g_GM != NULL && p_GameManager_AddRuby != NULL && p_il2cpp_string_new != NULL) {
                p_GameManager_AddRuby(g_GM, p_il2cpp_string_new("1000"));
                Toast(env, obj, OBFUSCATE("Hexa Mods: Ruby +1.000"), ToastLength::LENGTH_SHORT);
            } else {
                Toast(env, obj, OBFUSCATE("Hexa Mods: Masuk ke dalam game dulu"), ToastLength::LENGTH_SHORT);
            }
            break;
        case 11:
            // Hexa: Level Up — GameManager.LevelUp @0x1EB3158 (tombol sekali jalan)
            if (g_GM != NULL && p_GameManager_LevelUp != NULL) {
                p_GameManager_LevelUp(g_GM);
                Toast(env, obj, OBFUSCATE("Hexa Mods: Level Up"), ToastLength::LENGTH_SHORT);
            } else {
                Toast(env, obj, OBFUSCATE("Hexa Mods: Masuk ke dalam game dulu"), ToastLength::LENGTH_SHORT);
            }
            break;
        case 12:
            // Hexa: Unlock All Costumes — GameManager.IsCostumeUnlocked @0x1EBD358
            feat_UnlockCostume = boolean;
            break;
        case 13:
            // Hexa: Free Hero Purchase — PartySelectionService.Purchase @0x1D6A230
            feat_FreeHero = boolean;
            break;
    }
}

__attribute__((constructor))
void lib_main() {
    // Create a new thread so it does not block the main thread, means the game would not freeze
    pthread_t ptid;
    pthread_create(&ptid, NULL, hack_thread, NULL);
}

int RegisterMenu(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("Icon"), OBFUSCATE("()Ljava/lang/String;"), reinterpret_cast<void *>(Icon)},
            {OBFUSCATE("IconWebViewData"),  OBFUSCATE("()Ljava/lang/String;"), reinterpret_cast<void *>(IconWebViewData)},
            {OBFUSCATE("IsGameLibLoaded"),  OBFUSCATE("()Z"), reinterpret_cast<void *>(isGameLibLoaded)},
            {OBFUSCATE("Init"),  OBFUSCATE("(Landroid/content/Context;Landroid/widget/TextView;Landroid/widget/TextView;)V"), reinterpret_cast<void *>(Init)},
            {OBFUSCATE("SettingsList"),  OBFUSCATE("()[Ljava/lang/String;"), reinterpret_cast<void *>(SettingsList)},
            {OBFUSCATE("GetFeatureList"),  OBFUSCATE("()[Ljava/lang/String;"), reinterpret_cast<void *>(GetFeatureList)},
    };

    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Menu"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;
    return JNI_OK;
}

int RegisterPreferences(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("Changes"), OBFUSCATE("(Landroid/content/Context;ILjava/lang/String;IZLjava/lang/String;)V"), reinterpret_cast<void *>(Changes)},
    };
    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Preferences"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;
    return JNI_OK;
}

int RegisterMain(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("CheckOverlayPermission"), OBFUSCATE("(Landroid/content/Context;)V"), reinterpret_cast<void *>(CheckOverlayPermission)},
    };
    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Main"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;

    return JNI_OK;
}

extern "C"
JNIEXPORT jint JNICALL
JNI_OnLoad(JavaVM *vm, void *reserved) {
    JNIEnv *env;
    vm->GetEnv((void **) &env, JNI_VERSION_1_6);
    if (RegisterMenu(env) != 0)
        return JNI_ERR;
    if (RegisterPreferences(env) != 0)
        return JNI_ERR;
    if (RegisterMain(env) != 0)
        return JNI_ERR;
    return JNI_VERSION_1_6;
}
