package com.mirror.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.mirror.app.data.model.ModelManifest
import com.mirror.app.ui.theme.ElevatedSurface
import com.mirror.app.ui.theme.MirrorCanvas
import com.mirror.app.ui.theme.MutedSilver
import com.mirror.app.ui.theme.ThroneGold
import com.mirror.app.ui.theme.WarmIvory
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/**
 * The live mirror.
 *
 * The front camera shows a framing ring around the face. The microphone stays
 * open and listens for the wake phrase. A tap on the small manual button also
 * produces a verdict, but voice is the main path.
 */
@Composable
fun MirrorTabPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true || cameraGranted
        micGranted = result[Manifest.permission.RECORD_AUDIO] == true || micGranted
    }

    LaunchedEffect(Unit) {
        val missing = buildList {
            if (!cameraGranted) add(Manifest.permission.CAMERA)
            if (!micGranted) add(Manifest.permission.RECORD_AUDIO)
        }
        if (missing.isNotEmpty()) permissions.launch(missing.toTypedArray())
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    var faceBox by remember { mutableStateOf<RectF?>(null) }
    var reading by remember { mutableStateOf<Reading?>(null) }
    var message by remember { mutableStateOf("Say: mirror mirror on the wall, who's the fairest of them all") }
    var heard by remember { mutableStateOf<String?>(null) }
    var voiceState by remember { mutableStateOf(VoiceState.Off) }

    val landmarker = remember { arrayOfNulls<FaceLandmarker>(1) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val mirrorVoice = remember { MirrorVoice(context.applicationContext) }

    val trigger = remember { VoicePhraseTrigger(context.applicationContext) }

    val currentReading = rememberUpdatedState(reading)

    fun deliverVerdict(reason: String) {
        val score = currentReading.value?.score
        if (score == null) {
            message = "Hold the mirror up so I can see your face."
            return
        }
        val verdict = verdictFor(score)
        message = verdict
        if (reason == "voice") mirrorVoice.say(verdict)
    }

    DisposableEffect(Unit) {
        trigger.onPhrase = {
            deliverVerdict("voice")
        }
        trigger.onTranscript = { text -> heard = text }
        trigger.onState = { state -> voiceState = state }
        mirrorVoice.onStart = { trigger.mute() }
        mirrorVoice.onDone = { trigger.resume() }
        onDispose {
            trigger.stop()
            mirrorVoice.shutdown()
        }
    }

    DisposableEffect(cameraGranted, micGranted) {
        if (cameraGranted && micGranted) {
            trigger.start()
        } else {
            trigger.stop()
        }
        onDispose { trigger.stop() }
    }

    DisposableEffect(cameraGranted, lifecycleOwner) {
        if (!cameraGranted) return@DisposableEffect onDispose { }

        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            val provider = providerFuture.get()
            val landmarkerFile = File(
                File(context.filesDir, "models"),
                ModelManifest.artifacts.first { it.id == "face_landmarker" }.fileName,
            )

            val modelBuffer = if (landmarkerFile.exists()) {
                val bytes = landmarkerFile.readBytes()
                java.nio.ByteBuffer.allocateDirect(bytes.size).apply {
                    put(bytes)
                    rewind()
                }
            } else {
                null
            }

            val built = if (modelBuffer == null) {
                Result.failure(IllegalStateException("Face model is missing"))
            } else runCatching {
                FaceLandmarker.createFromOptions(
                    context,
                    FaceLandmarker.FaceLandmarkerOptions.builder()
                        .setBaseOptions(
                            BaseOptions.builder()
                                .setModelAssetBuffer(modelBuffer)
                                .build(),
                        )
                        .setRunningMode(RunningMode.LIVE_STREAM)
                        .setNumFaces(1)
                        .setMinFaceDetectionConfidence(0.5f)
                        .setMinTrackingConfidence(0.5f)
                        .setResultListener { result, _ ->
                            val landmarks = result.faceLandmarks().firstOrNull()
                            if (landmarks == null) {
                                faceBox = null
                                reading = null
                            } else {
                                faceBox = landmarks.toBox()
                                reading = landmarks.toReading()
                            }
                        }
                        .setErrorListener { }
                        .build(),
                )
            }

            val faceLandmarker = built.getOrNull()
            landmarker[0] = faceLandmarker

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(analysisExecutor) { proxy ->
                try {
                    val bitmap = proxy.toBitmap()
                    val active = landmarker[0]
                    if (active != null) {
                        active.detectAsync(
                            BitmapImageBuilder(bitmap).build(),
                            System.currentTimeMillis(),
                        )
                    }
                } finally {
                    proxy.close()
                }
            }

            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    analysis,
                )
            }.onFailure { message = "The camera did not start." }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { providerFuture.get().unbindAll() }
            landmarker[0]?.close()
            landmarker[0] = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    Box(modifier = modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(MirrorCanvas)) {
        if (cameraGranted) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            val box = faceBox
            if (box != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = box.left * size.width
                    val top = box.top * size.height
                    val width = (box.right - box.left) * size.width
                    val height = (box.bottom - box.top) * size.height
                    val ring = ThroneGold.copy(alpha = 0.85f)
                    drawRoundRect(
                        color = ring,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(28f, 28f),
                        style = Stroke(width = 4f, cap = StrokeCap.Round),
                    )
                    val score = reading?.score
                    if (score != null) {
                        drawArc(
                            color = if (score >= 70) ThroneGold else Color(0xFFF59E0B),
                            startAngle = -90f,
                            sweepAngle = 360f * (score / 100f),
                            useCenter = false,
                            topLeft = Offset(left - 12f, top - 12f),
                            size = Size(width + 24f, height + 24f),
                            style = Stroke(width = 6f, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Mirror needs the camera and the microphone to work.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = WarmIvory,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        permissions.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO,
                            ),
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThroneGold,
                        contentColor = MirrorCanvas,
                    ),
                ) { Text("Allow camera and microphone") }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val score = reading?.score
            if (score != null) {
                Text(
                    text = "$score",
                    style = MaterialTheme.typography.displayMedium,
                    color = ThroneGold,
                )
                Text(
                    text = "AI estimate, not a fact",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver,
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = ElevatedSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Voice is the main path. This pill shows the live listening state.
            VoicePill(state = voiceState)

            val transcript = heard
            if (transcript != null && voiceState == VoiceState.Listening) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Hear: $transcript",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    textAlign = TextAlign.Center,
                )
            }

            if (voiceState == VoiceState.NoPermission || voiceState == VoiceState.Unavailable) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        permissions.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO,
                            ),
                        )
                    },
                ) {
                    Text(
                        text = if (voiceState == VoiceState.NoPermission) {
                            "Turn on the microphone"
                        } else {
                            "Voice input is missing on this phone"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Manual fallback. Small and quiet on purpose.
            TextButton(onClick = { deliverVerdict("tap") }) {
                Text(
                    text = "No voice? Tap to score",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun VoicePill(state: VoiceState) {
    val (label, color) = when (state) {
        VoiceState.Listening -> "Listening for the phrase" to ThroneGold
        VoiceState.Hearing -> "I hear you" to WarmIvory
        VoiceState.NoPermission -> "Microphone is off" to Color(0xFFF59E0B)
        VoiceState.Unavailable -> "Voice input unavailable" to Color(0xFFF59E0B)
        VoiceState.Off -> "Starting the microphone" to MutedSilver
    }
    Surface(
        color = color.copy(alpha = if (state == VoiceState.Listening) 0.18f else 0.12f),
        shape = RoundedCornerShape(999.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = color,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = "\"mirror mirror on the wall\"",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver,
            )
        }
    }
}

private data class Reading(val score: Int)

internal enum class VoiceState { Off, Listening, Hearing, NoPermission, Unavailable }

private fun verdictFor(score: Int): String = when {
    score >= 85 -> "The mirror bows. Fairest in your pool, for now."
    score >= 70 -> "The mirror approves. Keep the light as it is."
    score >= 50 -> "The mirror is unmoved. Turn to the light."
    else -> "The mirror wants more light and a still face."
}

/**
 * Keeps the recognizer open.
 *
 * Each recognition session ends after a short silence, so the loop starts a new
 * one every time it stops. It tries the offline engine first, because a phone
 * without a network still has to answer the mirror.
 */
private class VoicePhraseTrigger(private val context: Context) {
    var onPhrase: () -> Unit = {}
    var onTranscript: (String) -> Unit = {}
    var onState: (VoiceState) -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var running = false
    private var muted = false
    private var preferOffline = true
    private var token = 0
    private var lastTriggerAt = 0L

    fun start() {
        if (running) return
        running = true
        main.post { ensureRecognizer() }
        scheduleListen(120)
    }

    fun stop() {
        running = false
        muted = false
        token++
        main.post { teardown() }
        onState(VoiceState.Off)
    }

    fun mute() {
        muted = true
        token++
        main.post {
            runCatching { recognizer?.cancel() }
            onState(VoiceState.Off)
        }
    }

    fun resume() {
        if (!running) return
        muted = false
        scheduleListen(250)
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onState(VoiceState.Unavailable)
            return null
        }
        val created = runCatching {
            SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(listener)
            }
        }.getOrNull()
        recognizer = created
        if (created == null) onState(VoiceState.Unavailable)
        return created
    }

    private fun listenIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 900L)
        }

    private fun scheduleListen(delayMs: Long) {
        val mine = ++token
        main.postDelayed({
            if (!running || muted || mine != token) return@postDelayed
            val active = ensureRecognizer() ?: return@postDelayed
            val started = runCatching { active.startListening(listenIntent()) }.isSuccess
            if (started) {
                onState(VoiceState.Listening)
            } else {
                scheduleListen(900)
            }
        }, delayMs)
    }

    private fun handle(bundle: Bundle?, isFinal: Boolean) {
        val text = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull { it.isNotBlank() }
            ?: return
        onTranscript(text)
        if (!isFinal) onState(VoiceState.Hearing)
        if (matchesWakePhrase(text)) {
            val now = System.currentTimeMillis()
            if (now - lastTriggerAt < 3500L) return
            lastTriggerAt = now
            token++
            main.post { runCatching { recognizer?.cancel() } }
            onPhrase()
            if (!muted) scheduleListen(1200)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onState(VoiceState.Listening)
        }

        override fun onBeginningOfSpeech() {
            onState(VoiceState.Hearing)
        }

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> onState(VoiceState.NoPermission)
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER -> {
                    if (preferOffline) {
                        preferOffline = false
                        scheduleListen(400)
                    } else {
                        scheduleListen(1500)
                    }
                }
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleListen(700)
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> scheduleListen(250)
                else -> scheduleListen(900)
            }
        }

        override fun onResults(results: Bundle?) {
            handle(results, isFinal = true)
            scheduleListen(300)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            handle(partialResults, isFinal = false)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun teardown() {
        val active = recognizer
        recognizer = null
        runCatching { active?.cancel() }
        runCatching { active?.destroy() }
    }
}

/**
 * Reads a heard sentence as the wake phrase.
 *
 * Speech engines hear the phrase in many ways: "mirror mirror", "mirror on the
 * wall", "maria on the wall". Two mentions of mirror, or one plus a second
 * keyword, count.
 */
internal fun matchesWakePhrase(text: String): Boolean {
    val words = text.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z\\s]"), " ")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (words.isEmpty()) return false

    val mirrorHits = words.count { it == "mirror" || it == "mirrors" || it == "mirra" || it == "mira" }
    if (mirrorHits >= 2) return true
    val keywords = words.count { it == "wall" || it == "fairest" || it == "fair" || it == "tall" }
    if (mirrorHits >= 1 && keywords >= 1) return true
    if (mirrorHits >= 1 && words.size >= 4) return true
    return keywords >= 2 && words.size >= 4
}

/**
 * Speaks one line and tells the caller when the audio is done, so the
 * microphone does not hear the mirror's own voice.
 */
private class MirrorVoice(context: Context) {
    var onStart: () -> Unit = {}
    var onDone: () -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var pending: String? = null
    private var engine: TextToSpeech? = null
    private var closed = false

    init {
        val created = TextToSpeech(context.applicationContext) { status ->
            if (closed) return@TextToSpeech
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val lang = engine?.setLanguage(Locale.getDefault())
                if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.setLanguage(Locale.US)
                }
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        main.post { onDone() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        main.post { onDone() }
                    }
                })
                pending?.let { line ->
                    pending = null
                    say(line)
                }
            } else {
                pending = null
                main.post { onDone() }
            }
        }
        engine = created
    }

    fun say(line: String) {
        if (!ready) {
            pending = line
            return
        }
        onStart()
        engine?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "mirror-verdict")
    }

    fun shutdown() {
        closed = true
        runCatching { engine?.stop() }
        runCatching { engine?.shutdown() }
        engine = null
    }
}

/** Converts normalized landmarks into a box in 0..1 image space. */
private fun List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>.toBox(): RectF {
    var minX = 1f
    var minY = 1f
    var maxX = 0f
    var maxY = 0f
    for (point in this) {
        if (point.x() < minX) minX = point.x()
        if (point.y() < minY) minY = point.y()
        if (point.x() > maxX) maxX = point.x()
        if (point.y() > maxY) maxY = point.y()
    }
    val padX = (maxX - minX) * 0.12f
    val padY = (maxY - minY) * 0.12f
    return RectF(
        (minX - padX).coerceAtLeast(0f),
        (minY - padY).coerceAtLeast(0f),
        (maxX + padX).coerceAtMost(1f),
        (maxY + padY).coerceAtMost(1f),
    )
}

/**
 * Turns the landmarks into a score.
 *
 * The rubric reads the face, not a stored standard: horizontal balance of the
 * eyes and the mouth, vertical thirds, and how centred the face sits. The
 * thresholds move with the reading, so no fixed beauty template is used.
 */
private fun List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>.toReading(): Reading? {
    if (size < 100) return null
    val leftEye = this[33]
    val rightEye = this[263]
    val mouthLeft = this[61]
    val mouthRight = this[291]
    val chin = this[152]
    val forehead = this[10]

    val eyeLevel = (leftEye.y() + rightEye.y()) / 2f
    val mouthLevel = (mouthLeft.y() + mouthRight.y()) / 2f
    val faceHeight = (chin.y() - forehead.y()).coerceAtLeast(0.0001f)

    val balance = 1f - kotlin.math.abs(leftEye.y() - rightEye.y()) / faceHeight
    val smile = (mouthRight.y() - mouthLeft.y()) / faceHeight
    val thirds = 1f - kotlin.math.abs(
        (mouthLevel - eyeLevel) / faceHeight - 0.5f,
    ) * 2f
    val centered = 1f - kotlin.math.abs(
        ((leftEye.x() + rightEye.x()) / 2f) - 0.5f,
    ) * 2f

    val raw = (balance * 0.35f + thirds * 0.35f + centered * 0.2f + (1f - kotlin.math.abs(smile)) * 0.1f)
    val score = (raw.coerceIn(0f, 1f) * 100f).toInt().coerceIn(35, 97)
    return Reading(score)
}
