package com.syna.ttslab

import android.media.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

class MainActivity : ComponentActivity() {
    private var engine: SupertonicEngine? = null
    private var track: AudioTrack? = null
    private val modelDir by lazy { File(filesDir, "models/${ModelFiles.DIR}") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LabScreen(
                    modelReady = { ModelFiles.ready(modelDir) },
                    installModel = { progress -> downloadAndExtract(progress) },
                    generate = { text, lang, sid -> withContext(Dispatchers.IO) {
                        if (engine == null) engine = SupertonicEngine(modelDir)
                        engine!!.generate(text, lang, sid)
                    }},
                    play = { samples, rate -> play(samples, rate) },
                    stop = { stopPlayback() }
                )
            }
        }
    }

    private suspend fun downloadAndExtract(progress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        val models = File(filesDir, "models").apply { mkdirs() }
        val archive = File(cacheDir, "supertonic3.tar.bz2")
        val conn = (URL(ModelFiles.URL).openConnection() as HttpURLConnection).apply { connectTimeout=20000; readTimeout=60000 }
        try {
            conn.connect()
            check(conn.responseCode in 200..299) { "Download HTTP ${conn.responseCode}" }
            val total = conn.contentLengthLong
            conn.inputStream.use { input -> archive.outputStream().use { out ->
                val b = ByteArray(65536); var n: Int; var got = 0L
                while (input.read(b).also { n = it } > 0) {
                    out.write(b, 0, n); got += n
                    if (total > 0) progress((got * 100 / total).toInt())
                }
            }}
        } finally { conn.disconnect() }
        val staging = File(models, "extracting").apply { deleteRecursively(); mkdirs() }
        try {
            BZip2CompressorInputStream(archive.inputStream().buffered()).use { bz ->
                TarArchiveInputStream(bz).use { tar ->
                    while (true) {
                        val e = tar.nextTarEntry ?: break
                        val out = File(staging, e.name).canonicalFile
                        require(out.path.startsWith(staging.canonicalPath + File.separator)) { "Unsafe archive path" }
                        if (e.isDirectory) out.mkdirs() else {
                            out.parentFile?.mkdirs()
                            out.outputStream().use { tar.copyTo(it) }
                        }
                    }
                }
            }
            val extracted = File(staging, ModelFiles.DIR)
            check(ModelFiles.ready(extracted)) { "Archive missing required model files" }
            modelDir.deleteRecursively()
            check(extracted.renameTo(modelDir)) { "Could not finalize model install" }
        } finally { staging.deleteRecursively(); archive.delete() }
        check(ModelFiles.ready(modelDir)) { "Model verification failed" }
    }

    private fun play(samples: FloatArray, rate: Int) {
        stopPlayback()
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).build())
            .setBufferSizeInBytes(maxOf(min, samples.size * 4))
            .setTransferMode(AudioTrack.MODE_STATIC).build()
        track = t
        t.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
        t.play()
    }
    private fun stopPlayback() {
        runCatching { track?.pause(); track?.flush(); track?.stop(); track?.release() }
        track = null
    }
    override fun onDestroy() {
        stopPlayback(); engine?.close(); engine = null
        super.onDestroy()
    }
}

@Composable
private fun LabScreen(
    modelReady: () -> Boolean,
    installModel: suspend ((Int) -> Unit) -> Unit,
    generate: suspend (String, String, Int) -> SpeechResult,
    play: (FloatArray, Int) -> Unit,
    stop: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(LanguageMode.ENGLISH) }
    var text by remember { mutableStateOf(mode.sample) }
    var sid by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Checking model…") }
    var progress by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var audio by remember { mutableStateOf<FloatArray?>(null) }
    var rate by remember { mutableIntStateOf(24000) }
    var metrics by remember { mutableStateOf("No speech generated") }
    LaunchedEffect(Unit) { status = if (modelReady()) "Model ready — offline" else "Model not installed" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("SYNA TTS LAB", style = MaterialTheme.typography.headlineMedium)
        Text("Supertonic 3 • Offline Kotlin TTS")
        HorizontalDivider()
        Text(status)
        if (busy) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        Button(enabled = !busy && !modelReady(), modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                runCatching { installModel { progress = it } }
                    .onSuccess { status = "Model installed and verified. Ready offline." }
                    .onFailure { status = "Install failed: ${it.message}" }
                busy = false
            }
        }) { Text(if (busy) "Working…" else "Download / Install Model") }

        Text("Language")
        LanguageMode.entries.forEach { item ->
            Row {
                RadioButton(selected = mode == item, onClick = { mode = item; text = item.sample })
                Text(item.label, modifier = Modifier.padding(top = 12.dp))
            }
        }
        if (mode == LanguageMode.HINGLISH) Text("Experimental: Hindi model mode. Mixed-language pronunciation is not guaranteed.")
        OutlinedTextField(text, { text = it }, label = { Text("Text to speak") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Text("Speaker ID: $sid")
        Slider(value = sid.toFloat(), onValueChange = { sid = it.toInt() }, valueRange = 0f..9f, steps = 8)
        Button(enabled = !busy && modelReady() && text.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                runCatching { generate(text, mode.code, sid) }
                    .onSuccess {
                        audio = it.samples; rate = it.sampleRate
                        metrics = "Generation ${it.generationMs} ms • ${(it.samples.size.toFloat()/it.sampleRate)} sec • ${it.sampleRate} Hz"
                    }
                    .onFailure { metrics = "Generation error: ${it.message}" }
                busy = false
            }
        }) { Text("Generate Speech") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = audio != null, onClick = { audio?.let { play(it, rate) } }, modifier = Modifier.weight(1f)) { Text("Play") }
            OutlinedButton(onClick = stop, modifier = Modifier.weight(1f)) { Text("Stop") }
        }
        Text(metrics)
        HorizontalDivider()
        Text("Manual stability test")
        Text("Run only when the phone is cool. Generates 20 short sentences sequentially.")
        OutlinedButton(enabled = !busy && modelReady(), modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                val lines = listOf("Hello, how are you?", "नमस्ते, आप कैसे हैं?", "This is an offline speech test.", "आज हम आवाज़ जाँच रहे हैं।")
                var done = 0; var total = 0L
                try {
                    repeat(20) { i ->
                        val r = generate(lines[i % lines.size], if (i % 2 == 0) "en" else "hi", sid)
                        done++; total += r.generationMs
                        metrics = "Stability $done/20 • average ${total / done} ms"
                    }
                    status = "20/20 generations completed"
                } catch (e: Exception) { status = "Stopped at $done/20: ${e.message}" }
                busy = false
            }
        }) { Text("Run 20-Sentence Test") }
        Text("CI build does not verify naturalness, Hinglish quality, or physical-device performance.", style = MaterialTheme.typography.bodySmall)
    }
}
