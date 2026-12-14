package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.aerix.bridge.PojavNavigator
import net.kdt.pojavlaunch.aerix.theme.AerixRadii
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.aerix.ui.LauncherSection

@Composable
fun FahimNodesServicesScreen(
    activity: FragmentActivity,
    navigate: (LauncherSection) -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AerixRadii.hero),
            color = AerixSurface.panel,
            border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.65f))
        ) {
            Column(
                Modifier.background(accent.copy(alpha = 0.08f)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("FROM FAHIMNODES", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("FahimNodes Services", color = AerixSurface.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text(
                    "FahimNodes provides hosting-related services and builds FN LAUNCHER, an Android launcher for Minecraft: Java Edition.",
                    color = AerixSurface.textSecondary, fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { PojavNavigator.openUrl(activity, "https://hub.fahimnodes.top") },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))
                    ) { Text("Visit FahimNodes Hub") }
                    Button(
                        onClick = { PojavNavigator.openWebsite(activity) },
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panelRaised, contentColor = AerixSurface.textPrimary)
                    ) { Text("FN LAUNCHER Website") }
                }
            }
        }

        LauncherUpdateCheckButton(
            activity = activity,
            modifier = Modifier.fillMaxWidth(),
            label = "Check FN LAUNCHER Updates"
        )

        InfoCard(
            title = "FahimNodes services",
            body = "Minecraft Hosting: Minecraft server plans, including BDIX-network options where available. Actual latency depends on your ISP and network route.\n\nBot Hosting: hosting for supported Discord and utility bots.\n\nVPS: virtual private servers for compatible projects and workloads. Locations, resources, stock and prices depend on the current offer."
        )
        InfoCard(
            title = "What FN LAUNCHER is",
            body = "FN LAUNCHER is a FahimNodes-branded Android launcher for Minecraft: Java Edition. It adapts the open-source PojavLauncher / MojoLauncher game-launching foundation and adds the FN interface, account screens, client tools and FahimNodes branding. It is not a new Minecraft game engine."
        )
        InfoCard(
            title = "FN LAUNCHER features",
            body = "• Minecraft Java Edition profile and instance management, including supported vanilla and modded loaders.\n\n• Microsoft, offline and supported external-auth account options, with skin and cape management.\n\n• Fast Client integration, modpack and content discovery, and supported game file tools.\n\n• Eleven renderer options, device/graphics settings and configurable in-game controls.\n\n• Eleven animated control themes, 25 wallpapers, six HD video clips and local music playlists.\n\n• Discord Rich Presence with Minecraft / Fast Client activity, FN LAUNCHER attribution and clickable website / Discord links.\n\n• In-app stable release checks and verified APK downloads."
        )
        InfoCard(
            title = "What you can do in the launcher",
            body = "• Sign in with a Microsoft Minecraft account, or use supported offline / external-auth account options.\n\n• Create and manage Minecraft instances, choose supported game versions and mod loaders, and browse compatible content sources.\n\n• Use FahimNodes Client tools, in-game controls, logs, file management and device/rendering settings.\n\n• Manage your character appearance locally, including supported skin and cape options. Custom cape equip is limited to Microsoft premium accounts in the account wardrobe.\n\n• Import music files from your device, make playlists, edit song titles and artist names, and play music in the launcher or in-game music panel."
        )
        InfoCard(
            title = "What the launcher does not provide",
            body = "FN LAUNCHER does not create a Minecraft hosting server, provision a VPS or process hosting payments. Hosting services are managed separately by the FahimNodes team.\n\nIt is a Java Edition launcher, not a Bedrock / console launcher. Game performance and compatibility depend on your phone, Android version, renderer, Minecraft version and the mods you install. Not every PC mod or shader will work on every device."
        )
        InfoCard(
            title = "Where to manage services",
            body = "Use the FahimNodes Hub for current service information. If a plan or region is not listed, contact the FahimNodes team to confirm availability before making a purchase."
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { PojavNavigator.openUrl(activity, "https://hub.fahimnodes.top") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))
            ) { Text("FahimNodes Hub") }
            Button(
                onClick = { PojavNavigator.openWebsite(activity) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panelRaised, contentColor = AerixSurface.textPrimary)
            ) { Text("FN LAUNCHER Website") }
            Button(
                onClick = { PojavNavigator.openUrl(activity, "https://dc.gg/Fahimnodes") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panelRaised, contentColor = AerixSurface.textPrimary)
            ) { Text("FahimNodes Discord") }
            Text(
                "Service availability, pricing and stock can change. Check the current Hub or ask the team for confirmation.",
                color = AerixSurface.textMuted, fontSize = 10.sp
            )
        }
        Spacer(Modifier.height(AerixSpacing.sm))
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AerixRadii.cardLarge),
        color = AerixSurface.panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, AerixSurface.borderSoft)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = AerixSurface.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(body, color = AerixSurface.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
