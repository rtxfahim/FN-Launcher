package net.kdt.pojavlaunch.aerix.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.platform.LocalContext
import net.kdt.pojavlaunch.aerix.theme.AerixSurface

@Composable
fun InGameMusicPanel(
    accent: Color,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var showingOnline by remember { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBack != null && visible) {
                TextButton(onClick = onBack) {
                    Text("‹ Back", color = AerixSurface.textPrimary)
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showingOnline) accent.copy(alpha = 0.22f) else AerixSurface.panel,
                onClick = { showingOnline = true }
            ) {
                Text(
                    "ONLINE",
                    color = if (showingOnline) accent else AerixSurface.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (!showingOnline) accent.copy(alpha = 0.22f) else AerixSurface.panel,
                onClick = { showingOnline = false }
            ) {
                Text(
                    "MY MUSIC",
                    color = if (!showingOnline) accent else AerixSurface.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }

        // Keep the online WebView alive at 1dp when another page is selected. SoundCloud's own
        // player can continue while the player browses the local library or resumes Minecraft.
        if (activity != null) {
            SoundCloudBrowserHost(
                activity = activity,
                visible = visible && showingOnline,
                onOpenLocalMusic = { showingOnline = false },
                modifier = if (visible && showingOnline) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.size(1.dp)
                }
            )
        } else if (visible && showingOnline) {
            Text(
                "Online music is unavailable in this activity.",
                color = AerixSurface.textSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (visible && !showingOnline) {
            LocalMusicLibraryPanel(
                accent = accent,
                modifier = Modifier.fillMaxWidth().weight(1f),
                onBack = null
            )
        }
    }
}
