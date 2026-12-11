package com.mirror.app.data.model

data class ModelArtifact(
    val id: String,
    val displayName: String,
    val fileName: String,
    val url: String,
    val expectedBytes: Long,
    val license: String,
    val sha256: String? = null,
    val archiveEntry: String? = null,
)
