package com.mirror.app.data.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

class ModelDownloadManager(
    private val modelDir: File,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {

    init {
        if (!modelDir.exists()) {
            modelDir.mkdirs()
        }
    }

    companion object {
        // The UI download and the background worker can run at the same time.
        private val downloadLock = Mutex()
    }

    fun fileFor(artifact: ModelArtifact): File = File(modelDir, artifact.fileName)

    fun isInstalled(artifact: ModelArtifact): Boolean {
        val file = fileFor(artifact)
        if (!file.isFile) return false
        return if (artifact.archiveEntry == null) {
            file.length() == artifact.expectedBytes
        } else {
            file.length() > 0L
        }
    }

    fun missingArtifacts(): List<ModelArtifact> =
        ModelManifest.artifacts.filterNot(::isInstalled)

    suspend fun download(
        artifact: ModelArtifact,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<File> = withContext(Dispatchers.IO) {
        downloadLock.withLock {
            runCatching {
            val target = fileFor(artifact)
            if (isInstalled(artifact)) {
                return@runCatching target
            }

            val temp = File(modelDir, "${artifact.fileName}.part")
            if (temp.exists()) {
                temp.delete()
            }

            val request = Request.Builder().url(artifact.url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed: HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Download failed: empty body")
                val total = body.contentLength().takeIf { it > 0L } ?: artifact.expectedBytes

                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var read = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count
                            onProgress(read, total)
                        }
                    }
                }
            }

            val downloadedBytes = temp.length()
            if (downloadedBytes != artifact.expectedBytes) {
                temp.delete()
                throw IOException(
                    "Size mismatch for ${artifact.fileName}: " +
                        "got $downloadedBytes, expected ${artifact.expectedBytes}",
                )
            }

            artifact.sha256?.let { expected ->
                val actual = sha256(temp)
                if (!actual.equals(expected, ignoreCase = true)) {
                    temp.delete()
                    throw IOException("Checksum mismatch for ${artifact.fileName}")
                }
            }

            val entry = artifact.archiveEntry
            if (entry != null) {
                val extracted = File(modelDir, "${artifact.fileName}.extract")
                if (extracted.exists()) {
                    extracted.delete()
                }
                extractZipEntry(temp, entry, extracted)
                if (target.exists()) {
                    target.delete()
                }
                if (!extracted.renameTo(target)) {
                    extracted.copyTo(target, overwrite = true)
                    extracted.delete()
                }
                temp.delete()
            } else if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }

            if (!target.isFile || target.length() <= 0L) {
                throw IOException("Installed model file is empty")
            }
                target
            }
        }
    }

    private fun extractZipEntry(zipFile: File, entryName: String, target: File) {
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == entryName) {
                    target.outputStream().use { output -> zip.copyTo(output) }
                    return
                }
                entry = zip.nextEntry
            }
        }
        throw IOException("Archive entry not found: $entryName")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }
}
