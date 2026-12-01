# Termux (`aarch64`) Android Build Environment Setup

This guide documents the exact setup required to build Ever-Dialer production release APKs directly on an `aarch64` Android device inside Termux.

## Prerequisites

- **Java 21** (`JAVA_HOME=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk/`)
- **Gradle** (`gradle` installed via Termux, e.g. Gradle 9.9.3)
- **Native `aapt2` and `aidl`**

Install the native `aarch64` build tools from Termux:

```bash
pkg install -y aapt2 aidl
```

> **Why this is required:** Google's official Android SDK `build-tools` ship `x86_64` Linux binaries for `aapt2` and `aidl`, which fail on `aarch64` with `syntax error: unexpected '('`.

## 1. Install Android SDK Command-Line Tools

Termux does not have a writable `/tmp`, so download and extract into `$HOME/android-sdk`:

```bash
URL=$(curl -sL https://developer.android.com/studio | grep -oE 'https://dl.google.com/android/repository/commandlinetools-linux-[0-9]+_latest\.zip' | head -n1)
mkdir -p ~/android-sdk/cmdline-tools
curl -L "$URL" -o ~/android-sdk/cmdline-tools.zip
unzip -q ~/android-sdk/cmdline-tools.zip -d ~/android-sdk/cmdline-tools
mv ~/android-sdk/cmdline-tools/cmdline-tools ~/android-sdk/cmdline-tools/latest
rm ~/android-sdk/cmdline-tools.zip
```

## 2. Install SDK Platform & Build-Tools

Invoke `sdkmanager` with `bash` (direct execution fails in Termux if `/usr/bin/env` is unavailable):

```bash
yes | bash ~/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses
bash ~/android-sdk/cmdline-tools/latest/bin/sdkmanager \
  "platforms;android-36" \
  "build-tools;36.0.0" \
  "platform-tools"
```

## 3. Replace `x86_64` `aidl` and `aapt2` in `build-tools`

Symlink the native Termux `aidl` and `aapt2` binaries into `build-tools/36.0.0`:

```bash
ln -sf /data/data/com.termux/files/usr/bin/aidl ~/android-sdk/build-tools/36.0.0/aidl
ln -sf /data/data/com.termux/files/usr/bin/aapt2 ~/android-sdk/build-tools/36.0.0/aapt2
```

## 4. Configure `local.properties`

Create `local.properties` in the project root (`/sdcard/Ever-Dialer/local.properties`):

```properties
sdk.dir=/data/data/com.termux/files/home/android-sdk
```

## 5. Build the Production Release APK

Use `gradle` (rather than `./gradlew`, since `/sdcard` is mounted without execute permissions) and override Maven `aapt2` with Termux's native binary:

```bash
gradle :app:assembleGithubRelease -Pandroid.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
```

Other available release flavors:
- `:app:assembleFdroidRelease`
- `:app:assemblePlayRelease`
- `:app:assembleRelease` (builds all release variants)

Output APK location for `githubRelease`:
- `app/build/outputs/apk/github/release/app-github-release.apk`

## 6. Verify the APK Signature

```bash
bash ~/android-sdk/build-tools/36.0.0/apksigner verify --verbose \
  app/build/outputs/apk/github/release/app-github-release.apk
```
