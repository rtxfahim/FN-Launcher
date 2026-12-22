package net.kdt.pojavlaunch.aerix.bridge

import android.content.Context
import android.media.MediaPlayer
import net.kdt.pojavlaunch.R

/**
 * Plays the spoken launch intro without attaching a video surface.
 *
 * The source files are MP4s, but MediaPlayer is intentionally never given a Surface or display,
 * so only their audio tracks are rendered while Minecraft takes the foreground.
 */
internal object LaunchVoicePlayer {
    enum class Track { JAVA, FAST_CLIENT }

    @Volatile
    private var activePlayer: MediaPlayer? = null

    @Synchronized
    fun play(context: Context, track: Track) {
        stopLocked()
        val resourceId = when (track) {
            Track.JAVA -> R.raw.fn_java_launch_voice
            Track.FAST_CLIENT -> R.raw.fn_fast_client_launch_voice
        }

        val player = runCatching {
            MediaPlayer.create(context.applicationContext, resourceId)
        }.getOrNull() ?: return

        activePlayer = player
        player.setOnCompletionListener { completed ->
            synchronized(this) {
                if (activePlayer === completed) {
                    activePlayer = null
                    completed.release()
                }
            }
        }
        player.setOnErrorListener { failed, _, _ ->
            synchronized(this) {
                if (activePlayer === failed) activePlayer = null
                failed.release()
            }
            true
        }
        runCatching { player.start() }.onFailure {
            if (activePlayer === player) activePlayer = null
            runCatching { player.release() }
        }
    }

    @Synchronized
    private fun stopLocked() {
        activePlayer?.let { old ->
            activePlayer = null
            runCatching { old.stop() }
            runCatching { old.release() }
        }
    }
}
