package com.mirror.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelManifestTest {

    @Test
    fun `total download stays under the PRD cap`() {
        assertTrue(
            "Total was ${ModelManifest.totalBytes}",
            ModelManifest.totalBytes <= 62_000_000L,
        )
    }

    @Test
    fun `all five mandatory artifacts are present`() {
        val expected = setOf(
            "whistle",
            "face_landmarker",
            "mirage",
            "mobilefacenet",
            "tinystories",
        )
        assertEquals(expected, ModelManifest.artifacts.map { it.id }.toSet())
    }

    @Test
    fun `all licenses are commercial safe`() {
        val allowed = setOf("Apache-2.0", "MIT")
        ModelManifest.artifacts.forEach { artifact ->
            assertTrue(
                "${artifact.id} has ${artifact.license}",
                artifact.license in allowed,
            )
        }
    }

    @Test
    fun `ids and file names are unique`() {
        assertEquals(
            ModelManifest.artifacts.size,
            ModelManifest.artifacts.map { it.id }.toSet().size,
        )
        assertEquals(
            ModelManifest.artifacts.size,
            ModelManifest.artifacts.map { it.fileName }.toSet().size,
        )
    }

    @Test
    fun `the archive artifact has an entry`() {
        val zipped = ModelManifest.artifacts.filter { it.url.endsWith(".zip") }
        assertTrue(zipped.isNotEmpty())
        zipped.forEach { artifact ->
            assertTrue("${artifact.id} needs archiveEntry", artifact.archiveEntry != null)
        }
    }
}
