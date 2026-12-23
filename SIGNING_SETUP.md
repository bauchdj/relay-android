# Relay — Release Signing & GitHub Actions Setup

This repo is configured to build signed release APKs and AABs automatically via **GitHub Actions** (`.github/workflows/android-release.yml`) while keeping all private keys and passwords out of Git.

The app's `app/build.gradle.kts` `release` signing config expects:
- Key alias: `upload`
- Env vars: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`

---

## 1. Generate your upload keystore (one time, on your computer)

Run this in a terminal (requires Java `keytool`, included with Android Studio or Temurin JDK 17+):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

> **Back up `my-upload-key.jks` and both passwords safely** (e.g., in a password manager and encrypted backup). Never commit `.jks` files to Git (they are blocked by `.gitignore`).

---

## 2. Base64-encode the keystore (copy to clipboard)

- **macOS:**
  ```bash
  base64 -i my-upload-key.jks | pbcopy
  ```
- **Linux:**
  ```bash
  base64 -w 0 my-upload-key.jks
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Clipboard
  ```

---

## 3. Add GitHub Repository Secrets

Go to your repo on GitHub: **Settings → Secrets and variables → Actions → New repository secret**, and add these 3 secrets:

| Secret Name | Value |
| :--- | :--- |
| `UPLOAD_KEYSTORE_BASE64` | Base64 output from Step 2 |
| `STORE_PASSWORD` | The keystore password you chose in Step 1 |
| `KEY_PASSWORD` | The key password you chose in Step 1 (same as store password if unchanged) |

*(Optional: if you also build signed releases directly in AI Studio, add `STORE_PASSWORD` and `KEY_PASSWORD` in AI Studio's Secrets panel too.)*

---

## 4. Build & install an update on your phone

1. Bump `versionCode` (e.g., `1` → `2`) and `versionName` (e.g., `1.0` → `1.1`) in `app/build.gradle.kts`.
2. Push a version tag:
   ```bash
   git tag v1.0
   git push origin v1.0
   ```
   *(Or run **Actions → Build Signed Android Release → Run workflow** manually.)*
3. Open **Releases** on GitHub from your Android phone, download `relay-*.apk`, and install right over your previous version.

> **Important:** Do **not** change `applicationId` (`com.aistudio.relay.qxmzkt`) after your first install, or Android will treat it as a separate app instead of an update.
