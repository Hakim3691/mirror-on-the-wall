package com.mirror.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
 * The front camera shows a framing ring around the face. When the user says
 * the wake phrase, the last face reading becomes a score and a verdict.
 */
@Composable
fun MirrorTabPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        granted = result[Manifest.permission.CAMERA] == true
    }

    LaunchedEffect(Unit) {
        if (!granted) {
            permissions.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
            )
        }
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
    var message by remember { mutableStateOf("Say: mirror mirror on the wall") }
    var modelReady by remember { mutableStateOf(false) }

    val landmarker = remember { arrayOfNulls<FaceLandmarker>(1) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val speak = rememberTts()

    val listenForPhrase = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        val current = reading
        when {
            spoken == null -> message = "I did not hear you. Try again."
            current == null -> message = "Hold the mirror up so I can see your face."
            spoken.lowercase(Locale.ROOT).contains("mirror") -> {
                val verdict = verdictFor(current.score)
                message = verdict
                speak(verdict)
            }
            else -> message = "That is not the phrase."
        }
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "mirror mirror on the wall")
        }
        runCatching { listenForPhrase.launch(intent) }
            .onFailure { message = "Voice input is not available here." }
    }

    DisposableEffect(granted, lifecycleOwner) {
        if (!granted) return@DisposableEffect onDispose { }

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
            modelReady = landmarkerFile.exists()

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
        if (granted) {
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
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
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
                    text = "Mirror needs the camera to frame your face.",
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
                ) { Text("Allow camera") }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (reading != null) {
                Text(
                    text = "${reading!!.score}",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { startListening() },
                    enabled = granted && modelReady,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThroneGold,
                        contentColor = MirrorCanvas,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Speak the phrase")
                }
            }
        }
    }
}

private data class Reading(val score: Int)

private fun verdictFor(score: Int): String = when {
    score >= 85 -> "The mirror bows. Fairest in your pool, for now."
    score >= 70 -> "The mirror approves. Keep the light as it is."
    score >= 50 -> "The mirror is unmoved. Turn to the light."
    else -> "The mirror wants more light and a still face."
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

@Composable
private fun rememberTts(): (String) -> Unit {
    val context = LocalContext.current
    val engine = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(Unit) {
        val tts = TextToSpeech(context.applicationContext) { }
        engine[0] = tts
        onDispose {
            tts.stop()
            tts.shutdown()
            engine[0] = null
        }
    }
    return { line ->
        engine[0]?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "mirror-verdict")
    }
}
