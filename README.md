# VaultMed for Android

Native **Kotlin + Jetpack Compose** companion app for [**VaultMed**](https://github.com/Hurican9ja/VaultMed) — a free-tier (`$0/month`), self-hosted family medical vault sharing the exact same Supabase backend as the Web & PWA app.

> **Disclaimer:** VaultMed is a document filing system, not a medical tool. Original PDFs and images remain the sole source of truth. It does not provide clinical advice or infer dosages/schedules.

## Highlights
- **Care Pocket Heart Design (`v1.3.0`):** Morning Lagoon (Light), Clear Night (OLED slate dark), optional Material You palette (`API 31+`), `Plus Jakarta Sans`, `tabular-nums`, hard `12sp` floor, and unified **5-slot floating pill nav bar** (`Home · Stats · + Add · Family · Settings`).
- **Apple-Inspired Onboarding & Intro:** 3.6s choreographed Care Pocket Heart intro with a synthesized warm F-Major 9 electric-piano jingle (zero bundled audio files, plays once on fresh install) morphing seamlessly into 4 bespoke interactive product stages (Family Record Fan, Live AI Scan Beam, Interactive Privacy Mode Demo, Doctor Card & Lab Trend Sparkline).
- **4 Theme-Synced Home-Screen Widgets (`+34 KB`):**
  1. **Vault Glance (`4×2`)** — report/med counts + Scan/Search/Stats shortcuts
  2. **Today's Meds (`4×2`)** — Morning/Afternoon/Night timeline with one-tap **Mark Taken**
  3. **Quick Capture (`4×1`)** — compact Search / Upload / ML Kit Scan pill
  4. **Family & Visits (`4×2`)** — circular family avatars, Doctor Card, and next follow-up countdown
  - Includes a **Private Home Widgets** toggle to mask medicine & visit names on unlocked screens.
- **Health Profiles ↔ Accounts (`0012`):** Works offline-first with encrypted local cache, Admin approval for `"That's me — Request Link"`, 1-tap linking, and Hold-to-Merge duplicate profiles.
- **Biometric App Lock & Low-End Optimization:** Fingerprint/face/PIN lock on cold start & background re-lock, `FLAG_SECURE` screenshot blocking, bitmap downsampling (`inSampleSize`), and auto `FULL`/`LITE` performance tiering.
- **Built-In GitHub Releases Self-Updater (optional):** Checks your own public APK-only releases repo (`latest.json` + SHA-256 verification).

## Build Your Own VaultMed APK ($0/month)

### Prerequisites
- **JDK 17** (e.g. Eclipse Temurin 17 or Android Studio's bundled JBR)
- **Android SDK 36** (`minSdk = 26`, `targetSdk = 36`)
- A free **Supabase** project configured with all 12 migrations (`0001`–`0012`) from the [VaultMed web repo](https://github.com/Hurican9ja/VaultMed).

### 1. Configure `local.properties`
Copy `local.properties.example` to `local.properties` and fill in your Supabase URL & public/anon key (never use `service_role`):

```bash
cp local.properties.example local.properties
```

```properties
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_ANON_KEY=your-publishable-or-anon-key
# Optional: leave blank to disable in-app update checks
UPDATE_GITHUB_REPO=YOUR_GITHUB_USER/VaultMed-Releases
```

### 2. Configure Permanent Signing Key (Recommended for Upgrades)
If you skip this, Gradle falls back to the debug key. To ship seamless in-place updates for your family:

```bash
keytool -genkeypair -v -keystore vaultmed-release.jks -alias vaultmed -keyalg RSA -keysize 2048 -validity 10000
cp keystore.properties.example keystore.properties
```

Edit `keystore.properties` with your `.jks` path and password. **Never commit `keystore.properties` or `*.jks`!**

### 3. Build Release APK
```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk` (~`4.7 MB`).

### 4. (Optional) Enable In-App Updates via GitHub Releases
1. Create a public, **APK-only** repository (no source or keys needed), e.g. `YOUR_USER/VaultMed-Releases`.
2. Set `UPDATE_GITHUB_REPO=YOUR_USER/VaultMed-Releases` in `local.properties`.
3. When publishing a release tag (e.g. `v1.2.1`), attach the signed APK and a **BOM-less UTF-8** `latest.json`:
   ```json
   {
     "versionCode": 20,
     "versionName": "1.2.1",
     "apkUrl": "https://github.com/YOUR_USER/VaultMed-Releases/releases/download/v1.2.1/VaultMed-v1.2.1.apk",
     "sha256": "<lowercase-sha256-of-apk>",
     "sizeBytes": 4910129,
     "notes": "Release notes here"
   }
   ```

See [`RELEASE_GUIDE.md`](RELEASE_GUIDE.md) for the exact release checklist.

## Security
- No `service_role` keys or Gemini API keys are stored in the APK.
- All user data access is enforced by Supabase Row Level Security (`public` / `space` / `private`) and non-public Storage signed URLs.
- Raw HTTP/JWT errors are never surfaced in the UI.

## License
MIT — see [`LICENSE`](LICENSE).
