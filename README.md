# YBPUT RE-LAB 2.0 — Native Android project

A Kotlin + Jetpack Compose Android application skeleton for Android 8.0+ (tested target: Android 13 / API 33), no root required.

## What is implemented
- Native Android UI and dashboard.
- APK selection through Storage Access Framework (no broad storage permission).
- APK ZIP archive inspection.
- SHA-256 calculation.
- Basic package/version metadata extraction via PackageManager.
- DEX and native-library inventory.
- Exportable plain-text inspection report.

## Engine status — important
This project does **not** falsely claim that the supplied desktop/JVM distributions are native Android engines.

- JADX 1.5.7 ZIP contains CLI/GUI launchers and `jadx-1.5.7-all.jar`; upstream describes it as CLI/GUI requiring Java 11+ and its normal launch scripts. Android ART is not a general desktop JRE.
- Apktool 3.0.3 JAR is a JVM command-line application. The official Apktool FAQ says direct Android-device execution is not officially supported because of `aapt` and `java.nio` incompatibilities.
- Putting either JAR inside an APK does not make it executable. A real on-device engine needs a tested Android port/native toolchain or a separately provisioned worker. This build marks both as PENDING.

## Build
Requirements: Android Studio with Android SDK Platform 35, JDK 17, and Gradle 8.9-compatible wrapper.

1. Open this folder in Android Studio.
2. Allow Gradle sync and install missing SDK components.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Or from a machine with Gradle installed:

```bash
gradle assembleDebug
```

The generated debug APK is installable for testing. For release distribution, configure a private signing key and build a signed release APK. Do not share signing keys.

## Supplied tool files
The uploaded `jadx-1.5.7.zip` and `apktool_3.0.3.jar` are not copied into the APK because doing so would add size without providing a working Android runtime. Keep the original files as external tool payloads until a compatible execution strategy is implemented and tested.

## Next engine integration milestones
1. JADX: evaluate `jadx-core`/library API on Android ART, resolve Java API/dependency incompatibilities, then implement cancellable background jobs and output browsing.
2. Apktool: evaluate `apktool-lib` plus an Android-compatible `aapt`/`aapt2` and filesystem strategy. Official desktop CLI JAR alone is insufficient.
3. Add signing/export pipeline and validate APK signature and installability on Android 13.

## Safety
Use only APKs you own or are authorized to inspect. Re-signing modified APKs changes their signing identity; an update over the original app may fail unless signed with the same key.

## Build without a local PC
The repository includes `.github/workflows/android-build.yml`. If you push this project to a GitHub repository, open **Actions → Android Debug APK → Run workflow** (or push to `main`). Download the `ybput-re-lab-debug-apk` artifact from the completed workflow. This workflow is provided but has not been executed in this environment; treat the first run as a build verification step.
