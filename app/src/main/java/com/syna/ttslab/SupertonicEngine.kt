package com.syna.ttslab
import com.k2fsa.sherpa.onnx.*
import java.io.File

data class SpeechResult(val samples: FloatArray, val sampleRate: Int, val generationMs: Long)

class SupertonicEngine(modelDir: File) {
    private val tts: OfflineTts
    init {
        require(ModelFiles.ready(modelDir)) { "Model files incomplete" }
        val config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                supertonic = OfflineTtsSupertonicModelConfig(
                    durationPredictor = File(modelDir, "duration_predictor.int8.onnx").absolutePath,
                    textEncoder = File(modelDir, "text_encoder.int8.onnx").absolutePath,
                    vectorEstimator = File(modelDir, "vector_estimator.int8.onnx").absolutePath,
                    vocoder = File(modelDir, "vocoder.int8.onnx").absolutePath,
                    ttsJson = File(modelDir, "tts.json").absolutePath,
                    unicodeIndexer = File(modelDir, "unicode_indexer.bin").absolutePath,
                    voiceStyle = File(modelDir, "voice.bin").absolutePath
                ),
                numThreads = 2,
                debug = false
            )
        )
        tts = OfflineTts(config = config)
    }
    fun generate(text: String, lang: String, sid: Int): SpeechResult {
        require(text.isNotBlank())
        require(lang == "en" || lang == "hi")
        require(sid in 0..9)
        val cfg = GenerationConfig(sid = sid, speed = 1.0f, numSteps = 8, extra = mapOf("lang" to lang))
        val start = System.nanoTime()
        val audio = tts.generateWithConfigAndCallback(text = text, config = cfg, callback = { 1 })
        return SpeechResult(audio.samples, audio.sampleRate, (System.nanoTime() - start) / 1_000_000)
    }
    fun close() = tts.release()
}
