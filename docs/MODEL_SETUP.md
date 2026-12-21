# Offline model setup

On the Motorola, install the normal FRIDAY 0.2.0 ARM64 debug APK. No separate model import, download, service, account or microphone grant is needed to check the engine. Open **Voice Lab**, scroll to **Offline model**, confirm SHA-256 verified and tap **Test model loading**. A successful load shows measured milliseconds. The weights are released after the test.

## Rebuild from source on Windows

1. Use the [project setup](../README.md) with SDK Platform 37.1, NDK 28.2.13676358 and CMake 3.22.1 installed in Android Studio's SDK Manager.
2. From the repository root run the commands below. The preparation script needs PowerShell, curl.exe and tar.exe. Run it before the first Gradle sync. The two downloads total about 42 MB. Allow space for unpacking, compiler intermediates and Gradle caches.
3. The script verifies both downloads before use. For a network-free rebuild, keep the .speech folder locally and add --offline to Gradle when dependencies are cached. No service is contacted by FRIDAY.

```powershell
.\tools\prepare-speech.ps1
.\gradlew.bat assembleDebug
adb -d install -r .\app\build\outputs\apk\debug\app-debug.apk
```

| Asset | Pin | SHA-256 |
|---|---|---|
| [whisper.cpp source](https://github.com/ggml-org/whisper.cpp/releases/tag/v1.9.6) | v1.9.6 source tarball | 7ab15dc88022d2425ad94dcffd8abbf1b6d7018089b4e48d6b40780738e0b445 |
| [Whisper Tiny multilingual Q5_1](https://huggingface.co/ggerganov/whisper.cpp/blob/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-tiny-q5_1.bin) | 5359861c739e955e79d9a303bcbc70fb988958b1, 32,152,673 bytes | 818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7 |

The script prepares ignored .speech/whisper.cpp-1.9.6 and .speech/assets/ggml-tiny-q5_1.bin. Keep that assets directory dedicated to this model. Gradle verifies the model before building and packages it uncompressed. The app verifies the installed bytes off the UI thread before opening the native engine. Integrity checks protect against accidental substitution. They do not authenticate a replacement APK. Use the trusted signing key.

If verification fails, rerun preparation, rebuild and reinstall with -r. Never replace a pinned checksum simply to accept an unexpected download. This build requires arm64-v8a. Other ABIs and runtime model downloads are unsupported. The MIT notices for OpenAI Whisper weights and whisper.cpp are packaged under assets/licenses. No speech dependency is fetched at runtime.
