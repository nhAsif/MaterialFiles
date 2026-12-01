# Termux (`aarch64`) Build Guide for MaterialFiles

This guide documents how to build a release APK of **MaterialFiles** with R8 optimization directly on an `aarch64` Android device inside Termux.

> **Note:** The `release` build type in `app/build.gradle` already enables R8 code shrinking/optimization and resource shrinking (`minifyEnabled true`, `shrinkResources true`, `proguard-android-optimize.txt`).

## Prerequisites

- **Java 21** and **Gradle** (tested with Gradle 9.9.3)
- **Android SDK** in `~/android-sdk` with:
  - `platforms;android-37.2` (`compileSdk = 37`, `compileSdkMinor = 2`)
  - `build-tools;37.0.0` (`buildToolsVersion = '37.0.0'`)
  - `ndk;30.0.16248370` (`ndkVersion '30.0.16248370'`)
  - `cmake;3.22.1` (downloaded automatically by AGP on first CMake task)
- **Termux native build tools**:

```bash
pkg install -y aapt2 aidl clang cmake ninja lld llvm
```

> **Why this is required:** Google's official Android SDK `build-tools`, `cmake`, and `ndk` prebuilt toolchains ship `x86_64` Linux binaries, which fail on `aarch64` with `syntax error: unexpected '('` or `')'`.

## 1. Configure `local.properties`

Create `local.properties` in the project root (`/sdcard/projects/MaterialFiles/local.properties`):

```properties
sdk.dir=/data/data/com.termux/files/home/android-sdk
```

## 2. Symlink Native `aapt2` and `aidl` (`build-tools;37.0.0`)

```bash
ln -sf /data/data/com.termux/files/usr/bin/aidl ~/android-sdk/build-tools/37.0.0/aidl
ln -sf /data/data/com.termux/files/usr/bin/aapt2 ~/android-sdk/build-tools/37.0.0/aapt2
```

## 3. Symlink Native `cmake`, `ninja`, and NDK LLVM/Clang Tools

MaterialFiles compiles native C libraries (`hiddenapi` and `syscall` in `app/CMakeLists.txt`). After AGP installs `cmake/3.22.1` (or if it is already present in `~/android-sdk/cmake/3.22.1`), replace the `x86_64` binaries with Termux's native `aarch64` binaries:

```bash
ln -sf /data/data/com.termux/files/usr/bin/cmake ~/android-sdk/cmake/3.22.1/bin/cmake
ln -sf /data/data/com.termux/files/usr/bin/ninja ~/android-sdk/cmake/3.22.1/bin/ninja

for tool in clang clang++ clang-21 ld ld.lld lld \
  llvm-addr2line llvm-ar llvm-as llvm-cxxfilt llvm-dis llvm-dwarfdump \
  llvm-ifs llvm-lib llvm-link llvm-nm llvm-objcopy llvm-objdump \
  llvm-profdata llvm-ranlib llvm-rc llvm-readelf llvm-readobj \
  llvm-size llvm-strings llvm-strip llvm-symbolizer; do
  if [ -e "/data/data/com.termux/files/usr/bin/$tool" ]; then
    ln -sf "/data/data/com.termux/files/usr/bin/$tool" \
      ~/android-sdk/ndk/30.0.16248370/toolchains/llvm/prebuilt/linux-x86_64/bin/"$tool"
  fi
done
```

On `aarch64` Linux, the NDK CMake toolchain leaves `ANDROID_HOST_TAG` empty and looks for `toolchains/llvm/prebuilt/bin/clang` instead of `prebuilt/linux-x86_64/bin/clang`. Symlink the `prebuilt/linux-x86_64` subdirectories into `prebuilt/`:

```bash
for d in bin include lib libexec prebuilt_include share sysroot; do
  ln -sfn ~/android-sdk/ndk/30.0.16248370/toolchains/llvm/prebuilt/linux-x86_64/"$d" \
    ~/android-sdk/ndk/30.0.16248370/toolchains/llvm/prebuilt/"$d"
done
```

## 4. Configure Release Signing

`signing.gradle` reads `signing.properties` (see `signing.properties.example`) or environment variables (`STORE_FILE`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

For a local test/debug-signed release build, you can use `~/.android/debug.keystore` via environment variables with `--no-daemon` (Gradle's background daemon on Termux cannot inherit updated client environment variables):

```bash
STORE_FILE=/data/data/com.termux/files/home/.android/debug.keystore \
STORE_PASSWORD=android \
KEY_ALIAS=androiddebugkey \
KEY_PASSWORD=android \
gradle --no-daemon :app:assembleRelease \
  -Pandroid.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
```

> If you configure `signing.properties` in the project root instead, you can omit the environment variables and `--no-daemon`.

Use `gradle` rather than `./gradlew`, as `/sdcard` is mounted without execute permissions.

## 5. Output and Signature Verification

The R8-optimized release APK is written to:

- `app/build/outputs/apk/release/app-release.apk`

Verify the APK signature with `apksigner`:

```bash
bash ~/android-sdk/build-tools/37.0.0/apksigner verify --verbose \
  app/build/outputs/apk/release/app-release.apk
```

## 6. Fast Debug Builds (Local Testing)

For rapid local iteration on an `aarch64` device, avoid compiling unused ABIs and enable Gradle's build and configuration caches.

1. **Configure `~/.gradle/gradle.properties`** (keeps the repository clean while applying to all builds):

```properties
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.parallel=true
android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
```

2. **Build only `arm64-v8a` for `debug`:** Either keep `debug { ndk { abiFilters 'arm64-v8a' } }` in `app/build.gradle` under `buildTypes`, or pass it per command:

```bash
gradle :app:assembleDebug --offline -Pandroid.injected.build.abi=arm64-v8a
```

With `abiFilters 'arm64-v8a'` configured in `app/build.gradle` and `~/.gradle/gradle.properties` set up, run:

```bash
gradle :app:assembleDebug --offline
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Omit `--offline` when fetching new or updated dependencies, and run `gradle --stop` if stale daemons accumulate and consume memory.
