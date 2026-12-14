package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.aerix.theme.AerixSurface

/** Reuses the verified release updater for both Settings and FahimNodes Services. */
@Composable
internal fun LauncherUpdateCheckButton(
    activity: FragmentActivity,
    modifier: Modifier = Modifier,
    label: String = "Check Updates"
) {
    var showDialog by remember(activity) { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDialog = true },
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, AerixSurface.borderSoft),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AerixSurface.textPrimary)
    ) {
        Text(label)
    }

    if (showDialog) {
        LauncherUpdateDialog(
            activity = activity,
            automatic = false,
            onDismiss = { showDialog = false }
        )
    }
}
