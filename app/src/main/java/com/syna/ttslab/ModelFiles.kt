package com.syna.ttslab
import java.io.File
object ModelFiles {
    const val URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
    const val DIR = "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"
    val required = listOf("duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin")
    fun ready(dir: File) = required.all { File(dir, it).let { f -> f.isFile && f.length() > 0L } }
}
