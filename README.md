<div align="center">

<img src="https://raw.githubusercontent.com/Hurican9ja/VaultMed/main/public/mark.svg" alt="VaultMed logo" width="88" height="88" />

# VaultMed for Android

**Native Kotlin + Jetpack Compose companion app for [VaultMed](https://github.com/Hurican9ja/VaultMed) — private, offline-first, and $0/month.**

<p>
  <a href="https://github.com/Hurican9ja/VaultMed-Releases/releases/latest"><img src="https://img.shields.io/badge/Release-v1.3.2-1791A4?style=flat-square&logo=github&logoColor=white" alt="Release v1.3.2" /></a>
  <img src="https://img.shields.io/badge/APK-~4.7_MB-0C6170?style=flat-square" alt="APK ~4.7 MB" />
  <img src="https://img.shields.io/badge/Android-8.0+_(API_26–36)-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android API 26-36" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin and Jetpack Compose" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-F06B60?style=flat-square" alt="MIT License" /></a>
</p>

<p>
  <a href="#screenshots">Screenshots</a> •
  <a href="#highlights">Highlights</a> •
  <a href="#widgets">Widgets</a> •
  <a href="#build-your-own-apk">Build Guide</a> •
  <a href="#in-app-updates">Self-Updater</a> •
  <a href="#security">Security</a>
</p>

</div>

---

Shares the exact same Supabase backend, RLS rules, and design system as the [**VaultMed Web & PWA**](https://github.com/Hurican9ja/VaultMed) app — tuned for smooth 120Hz phones and low-end Android devices alike (`~4.7 MB` release APK).

> [!IMPORTANT]
> **Medical Disclaimer:** VaultMed is a document filing system, not a medical tool. Original PDFs and images remain the sole source of truth. It does not offer clinical advice or infer dosages or schedules.

---

## Screenshots

Captured on a Nothing Phone (1) running `v1.3.2` (sample mock data only):

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/01_family_vault.png" alt="Family Vault" width="220" />
      <br /><sub><b>Family Vault</b><br />One calm pocket</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/02_ai_scan.png" alt="AI Scan" width="220" />
      <br /><sub><b>Instant Capture</b><br />Auto-filed &amp; parsed</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/03_privacy_modes.png" alt="Privacy Modes" width="220" />
      <br /><sub><b>3-Mode Privacy</b><br />Interactive per report</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/04_doctor_card.png" alt="Doctor Card" width="220" />
      <br /><sub><b>Doctor Card</b><br />Trends, meds &amp; visits</sub>
    </td>
  </tr>
</table>

---

## Highlights

- **Flagship Native Design:** **Morning Lagoon** (Light), **Clear Night** (OLED slate dark), optional **Material You** dynamic color (`API 31+`), `Plus Jakarta Sans`, `tabular-nums`, hard `12sp` floor, and a unified **5-slot floating pill nav bar** (`Home · Stats · + Add · Family · Settings`) that collapses on scroll.
- **Bespoke First-Launch Intro:** A 3.6s choreographed **Lagoon Shield** intro with a synthesized warm F-Major 9 electric-piano jingle (zero bundled audio files, plays once on fresh install) that morphs smoothly into 4 interactive onboarding stages.
- **App Icon Shortcuts:** Long-press the launcher icon for distinct shortcuts to **Medicines**, **Doctor Card**, and **Scan Report**.
- **Health Profiles ↔ Accounts (`0012`):** Offline-first sync with admin approval for *"That's me — Request Link"*, 1-tap linking, and Hold-to-Merge duplicate profiles.
- **Smooth on Every Phone:** Biometric/PIN **App Lock** with `FLAG_SECURE` screenshot blocking, bitmap downsampling (`inSampleSize`), GPU-only transform animations, and automatic `FULL` / `LITE` performance tiering for lower-end devices.
- **Clean Error Handling:** Friendly user-facing error messages across the entire app — raw HTTP responses and tokens are never surfaced.

---

## Widgets

4 lightweight, theme-synced home-screen widgets (`+34 KB` APK overhead, zero extra dependencies) that automatically follow Light/Dark mode and Material You:

| Widget | Size | What It Shows |
|---|---|---|
| **Vault Glance** | `4×2` | Report & active medicine counts + Scan / Search / Stats shortcuts |
| **Today's Meds** | `4×2` | Morning / Afternoon / Night timeline with one-tap **Mark Taken** |
| **Quick Capture** | `4×1` | Compact Search / Upload / ML Kit Scan pill |
| **Family & Visits** | `4×2` | Family avatars, Doctor Card shortcut, and next follow-up countdown |

Toggle **Private Home Widgets** in **Settings** to mask medicine and visit names on unlocked screens.

---

## Build Your Own APK

### Prerequisites
- **JDK 17** (Eclipse Temurin 17 or Android Studio's bundled JBR)
- **Android SDK 36** (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`)
- A free **Supabase** project with all 12 migrations (`0001`–`0012`) from the [VaultMed web repo](https://github.com/Hurican9ja/VaultMed)

### 1. Configure `local.properties`

```bash
cp local.properties.example local.properties
```

Fill in your Supabase project credentials (**never** use `service_role`):

```properties
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_ANON_KEY=your-publishable-or-anon-key

# Optional: leave blank to disable in-app update checks
UPDATE_GITHUB_REPO=YOUR_GITHUB_USER/VaultMed-Releases
```

### 2. Configure a Signing Key (Recommended)

Skipping this falls back to the debug key. A permanent keystore lets your family install future updates right over the existing app:

```bash
keytool -genkeypair -v -keystore vaultmed-release.jks -alias vaultmed -keyalg RSA -keysize 2048 -validity 10000
cp keystore.properties.example keystore.properties
```

Update `keystore.properties` with your `.jks` path and password.

> [!WARNING]
> **Never commit `local.properties`, `keystore.properties`, or `*.jks`.** All three are already listed in `.gitignore`.

### 3. Build Release APK

```bash
./gradlew assembleRelease
```

The signed, R8-shrunk APK outputs to:

```text
app/build/outputs/apk/release/app-release.apk   (~4.7 MB)
```

---

## In-App Updates

VaultMed includes an optional built-in updater backed by GitHub Releases — completely free, no Play Store required:

1. Create a public, **APK-only** repository (no source code or keys), e.g. `YOUR_USER/VaultMed-Releases`.
2. Set `UPDATE_GITHUB_REPO=YOUR_USER/VaultMed-Releases` in `local.properties`.
3. Attach the signed APK and a **BOM-less UTF-8** `latest.json` to each release tag:

```json
{
  "versionCode": 23,
  "versionName": "1.3.2",
  "apkUrl": "https://github.com/YOUR_USER/VaultMed-Releases/releases/download/v1.3.2/VaultMed-v1.3.2.apk",
  "sha256": "<lowercase-sha256-of-apk>",
  "sizeBytes": 4927551,
  "notes": "Release notes here"
}
```

The app checks `latest.json`, verifies the APK's SHA-256 digest before handing off to Android's package installer, and surfaces clear in-app progress. Full checklist in [`RELEASE_GUIDE.md`](RELEASE_GUIDE.md).

---

## Security

- **Zero Bundled Secrets:** No `service_role` keys or Gemini API keys are ever compiled into the APK.
- **Database-Enforced Access:** All data visibility (`Public`, `Space`, `Private`) is enforced by Supabase Row Level Security and non-public Storage signed URLs.
- **Device Protection:** Optional biometric/PIN App Lock, `FLAG_SECURE` screen-capture blocking, and encrypted local preferences.
- **Safe Error Reporting:** All network/auth errors are mapped to plain-language messages before reaching snackbars or dialogs.

---

## Companion Repos

| Repo | Purpose |
|---|---|
| [`Hurican9ja/VaultMed`](https://github.com/Hurican9ja/VaultMed) | Web / PC / PWA source & Supabase migrations (`0001`–`0012`) |
| [`Hurican9ja/VaultMed-Android`](https://github.com/Hurican9ja/VaultMed-Android) | Native Android source (this repo) |
| [`Hurican9ja/VaultMed-Releases`](https://github.com/Hurican9ja/VaultMed-Releases) | Public APK-only releases & `latest.json` |

---

## License

Released under the [MIT License](LICENSE). Built with care for families managing their own health records.
