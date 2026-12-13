package net.kdt.pojavlaunch.aerix.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import androidx.annotation.RawRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.kdt.pojavlaunch.R

/** Shared intro playback flag so popups, tours, and video wallpapers wait until the intro finishes. */
object AerixIntroState {
    var active by mutableStateOf(false)
        internal set
}

/**
 * Full-bleed intro splash player using the FN LAUNCHER video bundled in `R.raw.fn_loading_intro`.
 * The video is read directly from the installed APK; no network or external file is needed.
 * A branded FN cover remains visible until the first video frame is actually rendered.
 */
class AerixIntroController(
    private val activity: Activity,
    private val mainContent: View,
    private val onFinished: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content)
    private val introContainer: FrameLayout
    private val textureView: TextureView
    private val coverView: View
    private val touchBlocker: View

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var videoWidth = 1920
    private var videoHeight = 1080
    private var activeResId: Int = R.raw.fn_loading_intro
    private var playbackRetryAttempted = false
    private var firstFrameRendered = false
    private var finishing = false
    private var cleanedUp = false

    private val watchdogRunnable = Runnable { finishIntro(animate = true) }
    private val frameStallRunnable = Runnable {
        if (cleanedUp || finishing || firstFrameRendered) return@Runnable
        val st = textureView.surfaceTexture
        if (!playbackRetryAttempted && st != null) {
            playbackRetryAttempted = true
            startPlayback(st, R.raw.fn_loading_intro)
        } else {
            finishIntro(animate = true)
        }
    }

    private val surfaceTextureListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
            if (finishing || cleanedUp) return
            applyCenterCropTransform()
            startPlayback(surfaceTexture, activeResId)
        }

        override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
            applyCenterCropTransform()
        }

        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
            releasePlayer()
            return true
        }

        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
            if (!firstFrameRendered) {
                firstFrameRendered = true
                handler.removeCallbacks(frameStallRunnable)
                revealVideoSurface()
            }
        }
    }

    init {
        AerixIntroState.active = true
        activity.window.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        introContainer = FrameLayout(activity).apply {
            setBackgroundColor(Color.BLACK)
            clipChildren = true
            clipToPadding = true
        }

        textureView = TextureView(activity)
        // No logo or poster before playback: the intro shows only the bundled video.
        coverView = View(activity).apply {
            visibility = View.GONE
        }
        touchBlocker = View(activity).apply {
            isClickable = true
            isFocusable = true
            setOnTouchListener { _, _ -> true }
        }

        introContainer.addView(
            textureView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        introContainer.addView(
            coverView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        introContainer.addOnLayoutChangeListener { _, left, top, right, bottom, oldL, oldT, oldR, oldB ->
            if ((right - left) != (oldR - oldL) || (bottom - top) != (oldB - oldT)) {
                applyCenterCropTransform()
            }
        }

        contentRoot.addView(
            introContainer,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        contentRoot.addView(
            touchBlocker,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        textureView.surfaceTextureListener = surfaceTextureListener
        if (textureView.isAvailable) {
            textureView.surfaceTexture?.let { startPlayback(it, activeResId) }
        }
        // Safety deadline in case SurfaceTexture creation or prepareAsync stalls on an unusual device.
        handler.postDelayed(watchdogRunnable, STARTUP_WATCHDOG_MS)
    }

    private fun startPlayback(surfaceTexture: SurfaceTexture, @RawRes resId: Int) {
        releasePlayer()
        firstFrameRendered = false
        handler.removeCallbacks(frameStallRunnable)

        val player = MediaPlayer()
        mediaPlayer = player
        val surface = Surface(surfaceTexture)
        videoSurface = surface

        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            val afd = activity.resources.openRawResourceFd(resId)
                ?: error("Missing intro raw resource")
            afd.use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.setSurface(surface)
            player.isLooping = false
            player.setOnVideoSizeChangedListener { _, width, height ->
                if (width > 0 && height > 0) {
                    videoWidth = width
                    videoHeight = height
                    applyCenterCropTransform()
                }
            }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    firstFrameRendered = true
                    handler.removeCallbacks(frameStallRunnable)
                        revealVideoSurface()
                }
                false
            }
            player.setOnPreparedListener { mp ->
                if (finishing || cleanedUp) return@setOnPreparedListener
                if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                    videoWidth = mp.videoWidth
                    videoHeight = mp.videoHeight
                    applyCenterCropTransform()
                }
                val durationMs = mp.duration.takeIf { it in 1000..20_000 } ?: DEFAULT_DURATION_MS
                handler.removeCallbacks(watchdogRunnable)
                handler.postDelayed(watchdogRunnable, durationMs + 1_200L)
                mp.start()
                    handler.postDelayed(frameStallRunnable, FRAME_STALL_FALLBACK_MS)
            }
            player.setOnCompletionListener {
                finishIntro(animate = true)
            }
            player.setOnErrorListener { _, _, _ ->
                val st = textureView.surfaceTexture
                if (!playbackRetryAttempted && st != null) {
                    playbackRetryAttempted = true
                    startPlayback(st, R.raw.fn_loading_intro)
                } else {
                    finishIntro(animate = true)
                }
                true
            }
            handler.postDelayed(frameStallRunnable, FRAME_STALL_FALLBACK_MS)
            player.prepareAsync()
        }.onFailure {
            val st = textureView.surfaceTexture
            if (!playbackRetryAttempted && st != null) {
                playbackRetryAttempted = true
                startPlayback(st, R.raw.fn_loading_intro)
            } else {
                finishIntro(animate = true)
            }
        }
    }

    private fun revealVideoSurface() {
        if (cleanedUp || coverView.visibility == View.GONE) return
        coverView.animate().cancel()
        coverView.visibility = View.GONE
    }

    private fun applyCenterCropTransform() {
        val cw = textureView.width.takeIf { it > 0 } ?: introContainer.width
        val ch = textureView.height.takeIf { it > 0 } ?: introContainer.height
        val vw = videoWidth
        val vh = videoHeight
        if (cw <= 0 || ch <= 0 || vw <= 0 || vh <= 0) return

        // Scale normalized TextureView coordinates equally along X/Y proportionally to aspect ratio
        // so the video fills the entire screen (`maxOf`) without letterboxing or distortion.
        val scale = maxOf(cw.toFloat() / vw.toFloat(), ch.toFloat() / vh.toFloat())
        val scaledW = vw * scale
        val scaledH = vh * scale
        val sx = scaledW / cw.toFloat()
        val sy = scaledH / ch.toFloat()
        val matrix = Matrix().apply {
            setScale(sx, sy, cw / 2f, ch / 2f)
        }
        textureView.setTransform(matrix)
    }

    fun onPause() {
        finishIntro(animate = false)
    }

    fun onDestroy() {
        finishIntro(animate = false)
    }

    private fun finishIntro(animate: Boolean) {
        if (cleanedUp) return
        if (finishing) {
            if (!animate) cleanup()
            return
        }
        finishing = true
        handler.removeCallbacks(watchdogRunnable)
        handler.removeCallbacks(frameStallRunnable)
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)

        mainContent.alpha = 1f
        if (!animate || activity.isFinishing || activity.isDestroyed) {
            introContainer.animate().cancel()
            cleanup()
            return
        }

        // Hold the final frame during the crossfade so the home screen reveals smoothly.
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.pause()
            }
        }
        introContainer.animate()
            .alpha(0f)
            .setDuration(FADE_OUT_MS)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction { cleanup() }
            .start()
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                mp.setOnPreparedListener(null)
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                mp.setOnInfoListener(null)
                mp.setOnVideoSizeChangedListener(null)
                if (mp.isPlaying) mp.stop()
                mp.setSurface(null)
                mp.release()
            }
        }
        val surface = videoSurface
        videoSurface = null
        if (surface != null) {
            runCatching { surface.release() }
        }
    }

    private fun cleanup() {
        if (cleanedUp) return
        cleanedUp = true
        finishing = true
        handler.removeCallbacks(watchdogRunnable)
        handler.removeCallbacks(frameStallRunnable)
        textureView.surfaceTextureListener = null
        releasePlayer()
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        (introContainer.parent as? ViewGroup)?.removeView(introContainer)
        mainContent.alpha = 1f
        activity.window.setBackgroundDrawable(null)
        AerixIntroState.active = false
        onFinished()
    }

    companion object {
        private const val DEFAULT_DURATION_MS = 5_000
        private const val STARTUP_WATCHDOG_MS = 20_000L
        private const val FRAME_STALL_FALLBACK_MS = 8_000L
        private const val FADE_OUT_MS = 260L


    }
}
