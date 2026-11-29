package com.catco.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

class AcademyAudio(private val context: Context) {
    private var current: MediaPlayer? = null

    fun play(clip: String, slow: Boolean) {
        stop()
        val player = MediaPlayer()
        current = player
        try {
            player.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            context.assets.openFd("academy_audio/$clip.mp3").use { file ->
                player.setDataSource(file.fileDescriptor, file.startOffset, file.length)
            }
            player.setOnPreparedListener {
                if (current == it) {
                    if (slow) it.playbackParams = it.playbackParams.setSpeed(0.75f)
                    it.start()
                }
            }
            player.setOnCompletionListener { if (current == it) stop() }
            player.setOnErrorListener { failed, _, _ ->
                if (current == failed) stop()
                true
            }
            player.prepareAsync()
        } catch (failure: Exception) {
            stop()
            throw failure
        }
    }

    fun stop() {
        current?.release()
        current = null
    }
}
