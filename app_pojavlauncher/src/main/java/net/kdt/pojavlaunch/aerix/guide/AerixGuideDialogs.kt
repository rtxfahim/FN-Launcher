/*
 * First-run tutorial choice and completion dialogs for FN LAUNCHER.
 */
package net.kdt.pojavlaunch.aerix.guide

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager

@Composable
internal fun FirstRunTutorialOfferDialog(
    onStart: () -> Unit,
    onSkip: () -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f),
            shape = RoundedCornerShape(24.dp),
            color = AerixSurface.panel,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Welcome to FN LAUNCHER",
                    color = AerixSurface.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Take a quick interactive tour to learn where the main launcher features are. " +
                        "You will complete eight simple steps by tapping the highlighted controls.",
                    color = AerixSurface.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onSkip) {
                        Text("Skip Tutorial", color = AerixSurface.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = AerixSurface.onAccent
                        )
                    ) {
                        Text("Start Tutorial", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun GuideSuccessDialog(onDismiss: () -> Unit) {
    val accent = AerixThemeManager.currentAccent()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f),
            shape = RoundedCornerShape(24.dp),
            color = AerixSurface.panel,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Tutorial Completed!",
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "You have completed all eight steps. FN LAUNCHER is ready to use.",
                    color = AerixSurface.textPrimary
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = AerixSurface.onAccent
                    )
                ) {
                    Text("Let's Go")
                }
            }
        }
    }
}
