# External engine payloads

Keep the user-provided files outside the installable app for now:
- `jadx-1.5.7.zip`
- `apktool_3.0.3.jar`

They are desktop/JVM tool distributions, not Android install packages. Copying them into `app/src/main/assets` would not make them runnable on Android ART. Integrate only after validating a real Android-compatible engine adapter.
