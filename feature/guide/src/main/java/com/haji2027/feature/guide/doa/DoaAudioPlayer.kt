package com.haji2027.feature.guide.doa

import android.content.Context
import android.media.MediaPlayer

/**
 * Pemutar audio doa offline dari asset `assets/audio/doa/<id>.mp3`.
 * Satu instance per layar; panggil [stop] saat keluar/pindah doa.
 */
class DoaAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null

    /** Apakah doa/reading punya audio bundel. */
    fun hasAudio(id: String): Boolean = resolveAssetPath(id) != null

    /**
     * Putar audio doa. Mengembalikan false bila file tidak ada/gagal diputar.
     * [onComplete] dipanggil saat audio selesai atau error (bukan saat stop manual).
     */
    fun play(id: String, onComplete: () -> Unit = {}): Boolean {
        stop()
        val path = resolveAssetPath(id) ?: return false
        val mp = MediaPlayer()
        return try {
            // MediaPlayer tidak mendukung URI asset://; buka lewat AssetFileDescriptor.
            appContext.assets.openFd(path).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setOnCompletionListener {
                if (player === it) {
                    player = null
                    it.release()
                    onComplete()
                }
            }
            mp.setOnErrorListener { p, _, _ ->
                if (player === p) {
                    player = null
                    p.release()
                    onComplete()
                }
                true
            }
            mp.prepare()
            mp.start()
            player = mp
            true
        } catch (e: Exception) {
            mp.release()
            false
        }
    }

    fun stop() {
        player?.release()
        player = null
    }

    private fun resolveAssetPath(id: String): String? {
        val candidates = buildList {
            add(id)
            if (id.startsWith("read_")) add("doa_" + id.removePrefix("read_"))
            readingAudioAlias[id]?.let(::add)
        }
        return candidates.firstNotNullOfOrNull { candidate ->
            "audio/doa/$candidate.mp3".takeIf { assetExists(it) }
        }
    }

    private fun assetExists(path: String): Boolean = try {
        appContext.assets.openFd(path).use { true }
    } catch (e: Exception) {
        false
    }

    private companion object {
        // Layar baca doa memakai readingId dari content_v1.0.0.json yang namanya beda dari id katalog.
        val readingAudioAlias = mapOf(
            "read_talbiah_utama" to "doa_talbiyah",
            "read_tahlil_arafah" to "doa_arafah",
            "read_shofa_marwah" to "doa_shafa_marwah",
            "read_masyaril_haram" to "doa_masyaril_haram",
            "read_takbir_jumrah" to "doa_lempar_jumrah",
            "read_takbir_jumrah_11" to "doa_lempar_jumrah",
            "read_takbir_jumrah_12" to "doa_lempar_jumrah",
            "read_takbir_jumrah_13" to "doa_lempar_jumrah"
        )
    }
}
