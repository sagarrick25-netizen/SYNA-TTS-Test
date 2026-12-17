# CODEX HANDOFF — SYNA TTS Test Lab

Inspect this entire project. Complete it, build it, fix errors, and publish it to a NEW GitHub repository named `SYNA-TTS-Test`.

## Boundaries
- Do not modify the existing SYNA Assistant or SYNA Voice Lab repositories.
- No voice cloning, cloud APIs, subscriptions, analytics, ads, or telemetry.
- Do not claim physical-device tests unless actually run.
- Do not claim Hinglish is officially supported; it is experimental mixed-language input.
- Do not silently replace Supertonic 3.

## Official sources to inspect
1. Hindi model: https://k2-fsa.github.io/sherpa/onnx/tts/all/Hindi/supertonic-3-hi.html
2. General docs: https://k2-fsa.github.io/sherpa/onnx/tts/supertonic.html
3. Kotlin example: https://github.com/k2-fsa/sherpa-onnx/blob/master/kotlin-api-examples/test_supertonic_tts.kt
4. Android dependency docs: https://k2-fsa.github.io/sherpa/onnx/java-api/android.html
5. Model card/license: https://huggingface.co/Supertone/supertonic-3

The Kotlin example uses OfflineTtsConfig, OfflineTtsModelConfig, OfflineTtsSupertonicModelConfig, GenerationConfig, OfflineTts.generateWithConfigAndCallback(), and release().

Required model files:
duration_predictor.int8.onnx, text_encoder.int8.onnx, vector_estimator.int8.onnx, vocoder.int8.onnx, tts.json, unicode_indexer.bin, voice.bin.

Official model archive:
https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2

## Required work
1. Verify the exact sherpa-onnx Android dependency/version and ensure it contains Kotlin API plus ARM64 native libraries. If the current JitPack dependency is unsuitable, replace it with the official documented Android AAR/native library route. Do not guess coordinates.
2. Select compatible stable AGP, Kotlin, Compose, JDK, and Gradle versions. Generate and commit Gradle wrapper files.
3. Inspect every source file and fix compilation/runtime issues.
4. Complete safe model download/extraction into app-private storage. Verify all seven files exist; prevent archive path traversal; handle interrupted downloads and low storage.
5. Keep model weights out of GitHub and APK; download on first user request.
6. Ensure inference runs off the main thread; use lifecycle-safe audio playback and release native resources.
7. Include ARM64 support. Test x86_64 only if clean.
8. Add tests for language mapping, required model-file checks, and archive extraction safety.
9. Run `./gradlew testDebugUnitTest assembleDebug` and Android lint if feasible. Fix errors.
10. Add GitHub Actions build workflow and upload debug APK artifact.
11. Create a NEW public repo `SYNA-TTS-Test` under the authenticated user's GitHub account if permissions allow. If approval is required, stop and ask.
12. Push source, run Actions, verify result, and report repo URL, commit SHA, workflow URL, APK artifact name, exact tests, and remaining limitations.

## App behavior
- Compose dark UI, SYNA-inspired.
- English, Hindi, and Hinglish (experimental) selector.
- Editable text; sample sentences:
  English: "Hello, I am SYNA. How can I help you today?"
  Hindi: "नमस्ते, मैं साइना हूँ। आज मैं आपकी क्या मदद कर सकता हूँ?"
  Hinglish: "Hello, आज आपका दिन कैसा रहा? Can I help you with something?"
- Speaker selector IDs 0–9. Do not invent gender labels.
- Download/progress/status, Generate, Play, Stop.
- Show generation time and audio duration.
- Manual sequential 20-sentence stress test; never run automatically.
- Clear errors and offline-ready status.
- No microphone permission; no broad storage permission.
- Default 2 inference threads unless device testing justifies otherwise.

## Physical-device test (OPPO K14x, ARM64, 4 GB RAM)
1. Download model over Wi-Fi once.
2. Enable airplane mode.
3. Generate English, Hindi, Hinglish.
4. Judge pronunciation, naturalness, clipping, repeats, silence.
5. Run 20 short sentences sequentially.
6. Record cold/warm latency, approximate memory, crashes/ANRs, and temperature.
7. Stop if unusually hot or killed.
8. Report device results separately from CI.

Do not say fully verified if only CI passed.
