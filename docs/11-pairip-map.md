# 11 — PAIRIP MAP (GATE 0)

Dibuat otomatis oleh CI (job triage) 2026-12-26T04:29:52Z.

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

## 2. Dekode smali semua dex (apktool d -r = smali, resource mentah)

Direktori smali:

```
smali
smali_classes2
smali_classes3
smali_classes4
```
Daftar dex:

```
 10149212  1981-01-01 01:01   classes.dex
  7240432  1981-01-01 01:01   classes2.dex
  8973260  1981-01-01 01:01   classes3.dex
  2556916  1981-01-01 01:01   classes4.dex
```

Jumlah file smali com/pairip: **48** — daftar (relatif dari decode root):

```
smali/com/pairip/application/Application.smali
smali/com/pairip/licensecheck/ILicenseV2ResultListener$Stub.smali
smali/com/pairip/licensecheck/ILicenseV2ResultListener.smali
smali/com/pairip/licensecheck/LicenseActivity$$ExternalSyntheticLambda0.smali
smali/com/pairip/licensecheck/LicenseActivity$$ExternalSyntheticLambda1.smali
smali/com/pairip/licensecheck/LicenseActivity$$ExternalSyntheticLambda2.smali
smali/com/pairip/licensecheck/LicenseActivity$ActivityType.smali
smali/com/pairip/licensecheck/LicenseActivity.smali
smali/com/pairip/licensecheck/LicenseCheckException.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda0.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda1.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda10.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda11.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda12.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda13.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda14.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda15.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda16.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda17.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda18.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda19.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda2.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda20.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda21.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda22.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda23.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda24.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda25.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda3.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda4.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda5.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda6.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda7.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda8.smali
smali/com/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda9.smali
smali/com/pairip/licensecheck/LicenseClient$1.smali
smali/com/pairip/licensecheck/LicenseClient$2.smali
smali/com/pairip/licensecheck/LicenseClient$DelayedTaskExecutor.smali
smali/com/pairip/licensecheck/LicenseClient$DelayedTaskExecutorImpl.smali
smali/com/pairip/licensecheck/LicenseClient$ImmediateTaskExecutor.smali
smali/com/pairip/licensecheck/LicenseClient$LicenseCheckState.smali
smali/com/pairip/licensecheck/LicenseClient-IA.smali
smali/com/pairip/licensecheck/LicenseClient.smali
smali/com/pairip/licensecheck/LicenseContentProvider.smali
smali/com/pairip/licensecheck/LicenseResponseHelper.smali
smali/com/pairip/licensecheck/RepeatedCheckMetadata.smali
smali/com/pairip/licensecheck/TrialClient.smali
smali/com/pairip/licensecheck/TrialStatus.smali
```

### Kandidat Application class asli (kelas dengan .super Landroid/app/Application;)

```
smali/com/pairip/application/Application.smali
```

### Referensi string license/integrity di smali non-pairip

```
smali_classes4/okhttp3/internal/SuppressSignatureCheck.smali:1:.class public interface abstract annotation Lokhttp3/internal/SuppressSignatureCheck;
smali_classes4/okhttp3/internal/SuppressSignatureCheck.smali:3:.source "SuppressSignatureCheck.kt"
smali_classes4/okhttp3/internal/SuppressSignatureCheck.smali:30:        "Lokhttp3/internal/SuppressSignatureCheck;",
```

### Isi kelas kunci com/pairip (potongan)

#### application__Application

```smali
.class public Lcom/pairip/application/Application;
.super Landroid/app/Application;
.method public constructor <init>()V
    return-void
.method protected attachBaseContext(Landroid/content/Context;)V
    invoke-static {p1}, Lcom/pairip/licensecheck/LicenseClient;->checkLicense(Landroid/content/Context;)V
    return-void
```

#### licensecheck

```smali
.class public abstract Lcom/pairip/licensecheck/ILicenseV2ResultListener$Stub;
.super Landroid/os/Binder;
.method public constructor <init>()V
    const-string v0, "com.android.vending.licensing.ILicenseV2ResultListener"
    invoke-virtual {p0, p0, v0}, Lcom/pairip/licensecheck/ILicenseV2ResultListener$Stub;->attachInterface(Landroid/os/IInterface;Ljava/lang/String;)V
    return-void
.method private static readTypedObject(Landroid/os/Parcel;Landroid/os/Parcelable$Creator;)Ljava/lang/Object;
    invoke-virtual {p0}, Landroid/os/Parcel;->readInt()I
    return-object p0
.method public asBinder()Landroid/os/IBinder;
    return-object p0
.method public onTransact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z
    const-string v0, "com.android.vending.licensing.ILicenseV2ResultListener"
    invoke-virtual {p2, v0}, Landroid/os/Parcel;->enforceInterface(Ljava/lang/String;)V
    invoke-virtual {p3, v0}, Landroid/os/Parcel;->writeString(Ljava/lang/String;)V
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I
    invoke-static {p2, p3}, Lcom/pairip/licensecheck/ILicenseV2ResultListener$Stub;->readTypedObject(Landroid/os/Parcel;Landroid/os/Parcelable$Creator;)Ljava/lang/Object;
    invoke-virtual {p0, p1, p2}, Lcom/pairip/licensecheck/ILicenseV2ResultListener$Stub;->verifyLicense(ILandroid/os/Bundle;)V
    return v1
```

#### LicenseClient

```smali
.class public final synthetic Lcom/pairip/licensecheck/LicenseClient$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.method public synthetic constructor <init>(Landroid/content/Context;)V
    return-void
.method public final run()V
    invoke-static {p0}, Lcom/pairip/licensecheck/LicenseClient;->lambda$checkLicense$1(Landroid/content/Context;)V
    return-void
```

## 3. Manifest (aapt2 dump xmltree)

APPLICATION_NAME_ATTR=com.pairip.application.Application
ORIGINAL_APP=
LAUNCHER_ACTIVITY=com.gacogames.ec2bridge.EpicConquestPlayerActivity
PAIRIP_META=
PAIRIP_COMPONENTS=activity:com.pairip.licensecheck.LicenseActivity
PERMISSIONS=com.google.android.gms.permission.AD_ID|android.permission.INTERNET|android.permission.ACCESS_NETWORK_STATE|android.permission.WRITE_EXTERNAL_STORAGE|android.permission.READ_EXTERNAL_STORAGE|android.permission.READ_BASIC_PHONE_STATE|android.permission.USE_BIOMETRIC|android.permission.USE_FINGERPRINT|com.android.vending.BILLING|android.permission.ACCESS_ADSERVICES_TOPICS|android.permission.ACCESS_ADSERVICES_ATTRIBUTION|android.permission.WAKE_LOCK|android.permission.FOREGROUND_SERVICE|com.GacoGames.EC2.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION|com.android.vending.CHECK_LICENSE

Ringkasan manifest (parsed.env):

```
APPLICATION_NAME_ATTR=com.pairip.application.Application
ORIGINAL_APP=
LAUNCHER_ACTIVITY=com.gacogames.ec2bridge.EpicConquestPlayerActivity
PAIRIP_META=
PAIRIP_COMPONENTS=activity:com.pairip.licensecheck.LicenseActivity
PERMISSIONS=com.google.android.gms.permission.AD_ID|android.permission.INTERNET|android.permission.ACCESS_NETWORK_STATE|android.permission.WRITE_EXTERNAL_STORAGE|android.permission.READ_EXTERNAL_STORAGE|android.permission.READ_BASIC_PHONE_STATE|android.permission.USE_BIOMETRIC|android.permission.USE_FINGERPRINT|com.android.vending.BILLING|android.permission.ACCESS_ADSERVICES_TOPICS|android.permission.ACCESS_ADSERVICES_ATTRIBUTION|android.permission.WAKE_LOCK|android.permission.FOREGROUND_SERVICE|com.GacoGames.EC2.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION|com.android.vending.CHECK_LICENSE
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
32:    const-string v0, "com.android.vending.licensing.ILicenseV2ResultListener"
116:    const-string v0, "com.android.vending.licensing.ILicenseV2ResultListener"
55:    const-string v1, "PAYWALL"
66:    const-string v1, "ERROR_DIALOG"
27:    const-string v0, "UTF-8"
101:    const-string v1, "Invalid response"
126:    const-string v0, "LICENSE_DATA"
133:    const-string v0, "Invalid response"
138:    const-string v1, "\\."
181:    const-string v0, "RSA"
220:    const-string v2, "Could not create key specification from the public key"
232:    const-string v2, "Could not decode public key"
244:    const-string v3, "%s algorithm not found on device"
278:    const-string v0, "repeatedCheckTimeToRetryMillis"
280:    const-string v1, "repeatedCheckDurationToRetryMillis"
342:    const-string v1, "Invalid repeated check payload"
354:    const-string v1, "Could not decode json"
420:    const-string v0, "."
431:    const-string v0, "alg"
437:    const-string v1, "RS256"
446:    const-string v0, "SHA256withRSA"
455:    const-string p0, "packageName"
474:    const-string p1, "Package name doesn\'t match."
484:    const-string p1, "Response must be signed with RS256 algorithm."
498:    const-string v0, "Could not decode json"
565:    const-string p1, "Signature verification failed."
582:    const-string p2, "Could not base64 decode returned signature"
594:    const-string p2, "Could not parse returned signature."
606:    const-string p2, "Could not sign data with the public key"
618:    const-string p3, "Could not find %s algorithm on the device"
67:    const-string v1, "CHECK_REQUIRED"
78:    const-string v1, "FULL_CHECK_OK"
89:    const-string v1, "LOCAL_CHECK_OK"
100:    const-string v1, "LOCAL_CHECK_REPORTED"
111:    const-string v1, "REPEATED_CHECK_REQUIRED"
51:    const-string p1, "Time to retry must be positive."
61:    const-string p1, "Duration to retry must be positive."
86:    const-string v1, "Something went wrong"
93:    const-string v1, "Check that Google Play is enabled on your device and that you\'re using an up-to-date version before opening the app. If the problem persists try reinstalling the app."
100:    const-string v1, "Close"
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
