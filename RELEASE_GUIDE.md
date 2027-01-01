# VaultMed Android — Release & In-App Update Guide

VaultMed checks GitHub Releases once per day (and anytime via **Settings → App Updates → Check for Updates**).

When `UPDATE_GITHUB_REPO` is set in `local.properties`, VaultMed checks:
`https://api.github.com/repos/YOUR_GITHUB_USER/VaultMed-Releases/releases/latest`

> Keep your releases repo **public and APK-only** (zero source code, zero secrets). Set it in `local.properties`:
> ```properties
> UPDATE_GITHUB_REPO=your-username/your-releases-repo
> ```

---

## 1. One-Time Setup: Permanent Release Keystore

Before sharing the APK with family phones, create **one permanent signing key** so Android allows in-place updates forever (without uninstalling):

```powershell
keytool -genkey -v -keystore "C:\Keys\vaultmed-release.jks" `
  -keyalg RSA -keysize 2048 -validity 10000 -alias vaultmed
```

Back up `vaultmed-release.jks` and its passwords safely (never commit them to Git!).

---

## 2. Build a New Update

1. In `app/build.gradle.kts`, bump **both** `versionCode` (+1) and `versionName` (e.g. `16` / `"1.1.0"`).
2. Build the R8-shrunk release APK:
   ```powershell
   .\gradlew.bat assembleRelease --no-daemon
   ```
3. Compute its SHA-256 hash (optional — GitHub Releases also attaches `digest` automatically):
   ```powershell
   (Get-FileHash "app\build\outputs\apk\release\app-release.apk" -Algorithm SHA256).Hash.ToLower()
   ```

---

## 3. Publish to GitHub Releases

Create a new GitHub Release tagged **`v1.0.0`** (matching `versionName`) and attach:
1. **`app-release.apk`** (renamed e.g. `VaultMed-v1.0.0.apk`)
2. *(Recommended)* **`latest.json`**:
   ```json
   {
     "versionCode": 15,
     "versionName": "1.0.0",
     "apkUrl": "https://github.com/YOUR_GITHUB_USER/VaultMed-Releases/releases/download/v1.0.0/VaultMed-v1.0.0.apk",
     "sha256": "<64-char-lowercase-sha256>",
     "notes": "Initial public release of VaultMed Android."
   }
   ```

Within 24 hours (or immediately on **Check for Updates**), every family phone will show the update banner, download over HTTPS, verify SHA-256, and open Android's native **Update** dialog.

*(Each phone asks once to toggle **"Allow from this source"** for VaultMed — after that, updates are 1 tap.)*
