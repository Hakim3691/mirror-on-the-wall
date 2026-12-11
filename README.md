# Mirror on the wall

Production Android app for the Mirror PRD/TRD. Kotlin and Jetpack Compose, minSdk 26, targetSdk 35.

## What is built

- Reflective Dark Glass and Gilded Throne theme with the PRD colour tokens.
- Onboarding: welcome, 13+ age gate, Notice (AI scores, AI can make mistakes, public board required), Male/Female pool choice. Stored in DataStore.
- Model download manager: five pinned artifacts, progress, retry, background worker, size and SHA-256 checks.
- Mirror tab: front camera preview, MediaPipe face landmarker, framing ring and score arc, wake phrase ("mirror mirror on the wall") through Android speech input, verdict with Android TTS.
- Throne and Circle tabs: placeholder shells with the final copy.

## Build

You need JDK 17 and Android SDK 35.

```bash
./gradlew assembleDebug
./gradlew assembleRelease   # needs a signing config, see below
```

## Signing

The release keystore is not in this repo. Pass the signing values on the command line:

```bash
./gradlew assembleRelease \
  -Pandroid.injected.signing.store.file=/path/release.jks \
  -Pandroid.injected.signing.store.password=... \
  -Pandroid.injected.signing.key.alias=mirror \
  -Pandroid.injected.signing.key.password=...
```

Keep the keystore safe. Android needs the same key for every update.

## Model files

The five artifacts are listed in `ModelManifest.kt`.

- Cactus Whistle, MediaPipe Face Landmarker, and Cactus Mirage download from the official Hugging Face repos. URLs are pinned to a fixed revision.
- MobileFaceNet downloads the official Qualcomm TFLite zip and extracts `face_recognizer.tflite`. The original model is Apache-2.0.
- TinyStories: ~15M GGUF from tensorblock, Q3_K_M quantisation. License: MIT. SHA-256: 58e4a0c44851897f4007f9c9018822348f7d74851790fa0ea1370ed82c36e003, verified from Hugging Face.
- Total download is 61,625,500 bytes, under the 62 MB budget in the PRD.
- Every artifact has a fixed size and SHA-256 value. The downloader rejects a changed or truncated file. The extracted TFLite file is covered by the zip checksum.

Downloaded models live in `filesDir/models` and are excluded from Android backup. Photos never leave the device.

## Tests

```bash
./gradlew test
```

## Not done yet

- Mirage and TinyStories inference, and the full scoring and embedding pipeline. The Mirror tab scores from the face landmarks.
- Supabase backend, accounts, ranking, and Remove my data.
- Throne and Circle content.

## Notes

- The debug and release APKs build in this workspace. The release APK is signed and uploaded to GitHub Releases.
- The app was not run on a phone or emulator here, so the camera, voice, and TTS paths are untested on a device.
