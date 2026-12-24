package com.haji2027.feature.guide.doa

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

/**
 * Pemutar audio doa offline dari asset `assets/audio/doa/<doaId>.mp3`.
 * Satu instance per layar; panggil [stop] saat keluar/pindah doa.
 */
class DoaAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null

    fun play(doaId: String) {
        stop()
        player = MediaPlayer
            .create(appContext, Uri.parse("asset://audio/doa/$doaId.mp3"))
            ?.also { it.start() }
    }

    fun stop() {
        player?.release()
        player = null
    }
}