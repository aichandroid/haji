package com.haji2027.feature.guide.doa

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guard aset audio TTS (spec docs/SPEC-TTS-DOA.md): setiap doa di katalog
 * wajib punya file audio bundled di app/src/main/assets/audio/doa/<id>.mp3.
 */
class DoaAudioAssetsTest {

    private fun assetsDir(): File =
        File("../../app/src/main/assets").takeIf { it.exists() }
            ?: File("app/src/main/assets")

    @Test
    fun `every doa in catalog has a bundled audio asset`() {
        val json = File(assetsDir(), "doa_hajj_umrah.json").readText()
        val ids = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(json).map { it.groupValues[1] }.toList()
        assertTrue("Katalog doa tidak boleh kosong", ids.isNotEmpty())

        val audioDir = File(assetsDir(), "audio/doa")
        assertTrue("Folder audio/doa belum ada — jalankan scripts/generate_doa_audio.mjs", audioDir.isDirectory)

        val missing = ids.filter { !File(audioDir, "$it.mp3").exists() }
        assertTrue("Audio hilang untuk: $missing", missing.isEmpty())
    }
}