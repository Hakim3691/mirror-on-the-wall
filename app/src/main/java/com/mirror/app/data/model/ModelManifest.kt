package com.mirror.app.data.model

/**
 * The five downloadable artifacts from the PRD.
 *
 * URLs are pinned to a fixed revision. Sizes and SHA-256 values were taken
 * from the downloaded files, so the downloader rejects a changed or truncated
 * artifact.
 *
 * The MobileFaceNet artifact is the official Qualcomm TFLite zip. The
 * downloader extracts [ModelArtifact.archiveEntry] from it.
 *
 * TinyStories: licensed ~15M GGUF from tensorblock, Q3_K_M quantisation.
 * Q3_K_M keeps the five artifacts under the 62 MB download budget.
 */
object ModelManifest {

    val artifacts: List<ModelArtifact> = listOf(
        ModelArtifact(
            id = "whistle",
            displayName = "Cactus Whistle",
            fileName = "whistle.cact",
            url = "https://huggingface.co/Cactus-Compute/whistle/resolve/88cb00eeb8928ddbcd410b491584f938ba030b07/whistle.cact",
            expectedBytes = 16_919_407L,
            license = "Apache-2.0",
            sha256 = "b6e02f048568ac5d01a2042556c658061e699acbc0aa2a1439f52f3d461dffeb",
        ),
        ModelArtifact(
            id = "face_landmarker",
            displayName = "MediaPipe Face Landmarker",
            fileName = "face_landmarker.task",
            url = "https://huggingface.co/litert-community/MediaPipe-FaceLandmarker/resolve/cfb66f449dc5cb9f8dada3d52174d4cdae1c9ef1/face_landmarker.task",
            expectedBytes = 3_758_596L,
            license = "Apache-2.0",
            sha256 = "64184e229b263107bc2b804c6625db1341ff2bb731874b0bcc2fe6544e0bc9ff",
        ),
        ModelArtifact(
            id = "mirage",
            displayName = "Cactus Mirage",
            fileName = "mirage.cact",
            url = "https://huggingface.co/Cactus-Compute/mirage/resolve/3d03cee88c0acbe4e71b94b567ab14e6e55f40c9/mirage.cact",
            expectedBytes = 21_611_043L,
            license = "Apache-2.0",
            sha256 = "4249a0f7515272ff76b9414bec17d7e7daf84b15b66c7fb4f17fce1e66f9f237",
        ),
        ModelArtifact(
            id = "mobilefacenet",
            displayName = "MobileFaceNet",
            fileName = "face_recognizer.tflite",
            url = "https://qaihub-public-assets.s3.us-west-2.amazonaws.com/qai-hub-models/models/mobile_facenet/releases/v0.68.0/mobile_facenet-tflite-float.zip",
            expectedBytes = 5_308_070L,
            license = "Apache-2.0",
            sha256 = "110a1469df475c818a2b7f7744676f42160e0925367cb3b1a162460e37f2b0e7",
            archiveEntry = "mobile_facenet-tflite-float/face_recognizer.tflite",
        ),
        ModelArtifact(
            id = "tinystories",
            displayName = "TinyStories-15M",
            fileName = "tinyllama-15M-stories-Q3_K_M.gguf",
            url = "https://huggingface.co/tensorblock/tinyllama-15M-stories-GGUF/resolve/51b755181aac158c3ee689c0bd86f49a8291d1da/tinyllama-15M-stories-Q3_K_M.gguf",
            expectedBytes = 14_028_384L,
            license = "MIT",
            sha256 = "58e4a0c44851897f4007f9c9018822348f7d74851790fa0ea1370ed82c36e003",
        ),
    )

    val totalBytes: Long = artifacts.sumOf { it.expectedBytes }

    val totalMegabytes: Long = totalBytes / (1024L * 1024L)
}
