package net.kdt.pojavlaunch.aerix.music

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun InGameMusicPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    LocalMusicLibraryPanel(accent = accent, modifier = modifier, onBack = onBack)
}
