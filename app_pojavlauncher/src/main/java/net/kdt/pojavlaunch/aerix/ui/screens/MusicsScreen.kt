package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.aerix.music.LocalMusicLibraryPanel
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager

@Composable
fun MusicsScreen(activity: FragmentActivity, onBack: (() -> Unit)? = null) {
    LocalMusicLibraryPanel(
        accent = AerixThemeManager.currentAccent(),
        modifier = Modifier.fillMaxSize(),
        onBack = onBack
    )
}
