# Official Release Guide (Project Khata)

This repo now includes an official Android release workflow at `.github/workflows/android-release.yml`.

## What it builds
- Signed **AAB**: `app/build/outputs/bundle/release/*.aab`
- Signed **APK**: `app/build/outputs/apk/release/*.apk`

The workflow can upload these artifacts to an existing GitHub Release (or create one for a tag).

## Required GitHub repository secrets
Configure these in GitHub: **Settings → Secrets and variables → Actions → New repository secret**

| Secret | Description |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded upload keystore (`.jks`/`.keystore`) file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore/store password |
| `ANDROID_KEY_PASSWORD` | Key password |
| `ANDROID_KEY_ALIAS` | Key alias (e.g. `upload`) |

### Create `ANDROID_KEYSTORE_BASE64`
Linux/macOS:
```bash
base64 -w 0 my-upload-key.jks > keystore.b64
```

PowerShell:
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content keystore.b64
```

Copy the contents of `keystore.b64` into the `ANDROID_KEYSTORE_BASE64` secret.

## How to publish an official release with artifacts

### Option A: Tag-driven release (recommended)
1. Ensure secrets are configured.
2. Bump version in `app/build.gradle.kts` (`versionCode`, `versionName`) if needed.
3. Commit and push.
4. Create and push a tag:
   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```
5. The workflow builds signed AAB/APK and uploads them to the GitHub Release for that tag.

### Option B: Manual workflow dispatch
1. Run **Actions → Android Official Release → Run workflow**.
2. Optionally provide `tag_name` (e.g. `v1.0.0`) to attach artifacts to an existing release.
3. Download artifacts from the workflow run, or let it upload to the specified release.

## Local release build (when Android SDK + JDK are installed)
```bash
export KEYSTORE_PATH=/absolute/path/to/upload-keystore.jks
export STORE_PASSWORD='***'
export KEY_PASSWORD='***'
export KEY_ALIAS='upload'
./gradlew :app:bundleRelease :app:assembleRelease
```

Outputs:
- `app/build/outputs/bundle/release/`
- `app/build/outputs/apk/release/`

## Notes
- `app/build.gradle.kts` already has release signing config wired to env vars; `KEY_ALIAS` now defaults to `upload` if not set.
- `google-services` is configured with `MissingGoogleServicesStrategy.WARN`; add `app/google-services.json` if Firebase services are required at runtime.
- Do **not** commit keystores, `.env`, or signing passwords.
