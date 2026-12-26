# Engine compatibility assessment

## JADX 1.5.7
The uploaded ZIP contains `bin/jadx`, `bin/jadx-gui`, and `lib/jadx-1.5.7-all.jar`. Upstream documents the release as CLI/GUI tools and specifies Java 11+ for the standard distribution. It can be used as a library, but Android ART compatibility and the dependency surface must be validated before embedding. Current app therefore does not claim JADX decompilation is implemented.

## Apktool 3.0.3
The uploaded JAR manifest identifies `brut.apktool.Main` as the main class. The official FAQ says running Apktool directly on Android is not officially supported because of `aapt` and `java.nio` incompatibilities. A working native integration requires more than bundling this JAR: compatible aapt binaries, runtime/filesystem adaptation, framework-resource handling, and tests.

## Current app capability
APK archive inventory, basic package metadata, SHA-256, and report export only. Engine cards are deliberately marked PENDING.
