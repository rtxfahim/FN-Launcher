package net.kdt.pojavlaunch.aerix.music

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.widget.FrameLayout
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.aerix.theme.AerixSurface

/**
 * A single WebView kept mounted by AerixLauncherScreen while navigating between launcher pages.
 * SoundCloud serves the catalog and its own player; the launcher does not call an unofficial API
 * or extract media URLs.
 */
@SuppressLint("SetJavaScriptEnabled")
private class SoundCloudWebSession(context: Context) {
    val container = FrameLayout(context).apply { setBackgroundColor(AndroidColor.BLACK) }
    private var browser: WebView? = null
    private var loaded = false

    private fun webView(): WebView {
        browser?.let { return it }
        val created = WebView(container.context).apply {
            setBackgroundColor(AndroidColor.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            }
            CookieManager.getInstance().setAcceptCookie(true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    return scheme != "https" && scheme != "http"
                }
            }
        }
        browser = created
        container.addView(
            created,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        return created
    }

    fun openIfNeeded() {
        if (loaded) return
        webView().loadUrl(HOME_URL)
        loaded = true
    }

    fun search(query: String) {
        openIfNeeded()
        val clean = query.trim()
        if (clean.isEmpty()) {
            home()
            return
        }
        val target = Uri.parse("https://m.soundcloud.com/search/sounds")
            .buildUpon()
            .appendQueryParameter("q", clean)
            .build()
        webView().loadUrl(target.toString())
    }

    fun home() {
        webView().loadUrl(HOME_URL)
        loaded = true
    }

    fun back() {
        openIfNeeded()
        val view = webView()
        if (view.canGoBack()) view.goBack() else home()
    }

    fun pause() {
        browser?.evaluateJavascript(
            "(function(){document.querySelectorAll('audio,video').forEach(function(m){m.pause();});return true;})()",
            null
        )
    }

    fun destroy() {
        container.removeAllViews()
        browser?.let { view ->
            view.stopLoading()
            view.loadUrl("about:blank")
            view.removeAllViews()
            view.destroy()
        }
        browser = null
        loaded = false
    }

    companion object {
        private const val HOME_URL = "https://m.soundcloud.com/"
    }
}

@Composable
fun SoundCloudBrowserHost(
    activity: FragmentActivity,
    visible: Boolean,
    onOpenLocalMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = remember(activity) { SoundCloudWebSession(activity) }
    var query by rememberSaveable { mutableStateOf("") }

    DisposableEffect(session) {
        onDispose { session.destroy() }
    }
    LaunchedEffect(visible) {
        if (visible) session.openIfNeeded()
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { session.container },
            modifier = Modifier.fillMaxSize()
        )

        if (visible) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(AerixSurface.canvas.copy(alpha = 0.96f))
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it.take(120) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        label = { Text("Search SoundCloud") },
                        placeholder = { Text("Song, artist, Bangla, Hindi, phonk…") }
                    )
                    Button(
                        onClick = { session.search(query) },
                        enabled = query.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AerixSurface.accent,
                            contentColor = Color(0xFF241306)
                        )
                    ) {
                        Text("Search")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { session.back() },
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Back", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                    Button(
                        onClick = { session.home() },
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Home", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                    Button(
                        onClick = { session.pause() },
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Pause audio", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                    Button(
                        onClick = onOpenLocalMusic,
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("My Music", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                }
                Text(
                    "Public SoundCloud search · playback is provided by SoundCloud",
                    color = AerixSurface.textSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}
