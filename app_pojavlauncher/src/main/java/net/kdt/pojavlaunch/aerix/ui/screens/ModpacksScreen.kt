/*
 * Aerix Launcher UI layer for PojavLauncher.
 * "Our modpacks": the Team Aerix packs, each installable with a single press.
 *
 * The tab is two screens in one file, because they are two halves of one journey:
 *   * the folder grid - what packs exist, drawn as folders rather than as rows;
 *   * a pack's own page - its artwork, what it contains, and the build to install.
 *
 * The version choice lives on the pack page rather than on the folder, because a folder is a
 * name and a pack page is a decision: the same pack is normally built for more than one Minecraft
 * version, and installing the wrong build is the failure worth designing out.
 *
 * The catalogue is read over the network (see AerixModpackCatalog) so a pack never has to be
 * shipped inside the APK. When that read fails the page says so and offers to retry instead of
 * showing an empty list, because an empty catalogue is indistinguishable from a broken one.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package net.kdt.pojavlaunch.aerix.ui.screens

import android.graphics.BitmapFactory
import android.util.LruCache
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.bridge.PojavInstanceBridge
import net.kdt.pojavlaunch.aerix.client.AerixClientInstaller
import net.kdt.pojavlaunch.aerix.client.ClientVersions
import net.kdt.pojavlaunch.aerix.components.AerixImageWell
import net.kdt.pojavlaunch.aerix.fastclient.FastClientInstaller
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpack
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpackCatalog
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpackInstaller
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpackVersion
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.aerix.ui.LauncherSection
import net.kdt.pojavlaunch.instances.Instances
import net.kdt.pojavlaunch.utils.DownloadUtils
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
internal fun ModpacksScreen(navigate: (LauncherSection) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingArchive by remember { mutableStateOf<File?>(null) }
    var archiveInfo by remember { mutableStateOf<net.kdt.pojavlaunch.aerix.modpacks.LocalModpackArchiveInfo?>(null) }
    var packName by remember { mutableStateOf("") }
    var selectedGameVersion by remember { mutableStateOf("") }
    var isInspecting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var showVersionMenu by remember { mutableStateOf(false) }
    var selectedPack by remember { mutableStateOf<AerixModpack?>(null) }

    LaunchedEffect(Unit) {
        AerixModpackCatalog.load()
    }

    val archivePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                isInspecting = true
                importError = null
                archiveInfo = null
                pendingArchive = null
                try {
                    val copied = withContext(Dispatchers.IO) {
                        val displayName = runCatching {
                            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                                ?.use { cursor ->
                                    if (cursor.moveToFirst()) cursor.getString(0) else null
                                }
                        }.getOrNull()
                        val suffix = displayName?.substringAfterLast('.', "zip")?.take(8)
                            ?.replace(Regex("[^A-Za-z0-9]"), "")?.ifBlank { "zip" } ?: "zip"
                        val target = File(context.cacheDir, "fn_modpack_${System.currentTimeMillis()}.$suffix")
                        val input = context.contentResolver.openInputStream(uri)
                            ?: throw java.io.IOException("Android could not open the selected ZIP.")
                        input.use { source -> target.outputStream().use { output -> source.copyTo(output) } }
                        target
                    }
                    val info = AerixModpackInstaller.inspectLocalArchive(copied)
                    pendingArchive = copied
                    archiveInfo = info
                    packName = info.name
                    selectedGameVersion = info.gameVersions.firstOrNull().orEmpty()
                } catch (failure: Throwable) {
                    importError = failure.message ?: "Could not read this modpack archive."
                } finally {
                    isInspecting = false
                }
            }
        }
    }

    if (selectedPack == null) {
    ModpackFolders(
        packs = AerixModpackCatalog.packs,
        isLoading = AerixModpackCatalog.isLoading,
        catalogueError = AerixModpackCatalog.error,
        isBusy = isInspecting || AerixModpackInstaller.isInstalling,
        error = importError,
        onRetry = { scope.launch { AerixModpackCatalog.load(force = true) } },
        onOpenPack = { selectedPack = it },
        onUpload = {
            importError = null
            archivePicker.launch(arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
                "*/*"
            ))
        },
        onClearError = { importError = null }
    )
    } else {
        ModpackPage(
            pack = selectedPack!!,
            onBack = { selectedPack = null },
            navigate = navigate
        )
    }

    val info = archiveInfo
    val archive = pendingArchive
    if (info != null && archive != null) {
        Dialog(onDismissRequest = {
            if (!AerixModpackInstaller.isInstalling) {
                archive.delete()
                pendingArchive = null
                archiveInfo = null
                importError = null
            }
        }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AerixSurface.panel
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text(
                        "Import Modpack",
                        color = AerixSurface.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${info.format} · ${info.loader}",
                        color = AerixSurface.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = packName,
                        onValueChange = { packName = it.take(48) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Modpack name") }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Minecraft version", color = AerixSurface.textSecondary, style = MaterialTheme.typography.labelMedium)
                        Box {
                            Button(
                                onClick = { showVersionMenu = true },
                                enabled = info.gameVersions.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panelRaised),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    if (selectedGameVersion.isBlank()) "Version not detected" else "Minecraft $selectedGameVersion",
                                    color = AerixSurface.textPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = showVersionMenu,
                                onDismissRequest = { showVersionMenu = false }
                            ) {
                                info.gameVersions.forEach { version ->
                                    DropdownMenuItem(
                                        text = { Text("Minecraft $version") },
                                        onClick = {
                                            selectedGameVersion = version
                                            showVersionMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            "Version is read from the ZIP manifest. The launcher checks it before installing.",
                            color = AerixSurface.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (AerixModpackInstaller.isInstalling) {
                        LinearProgressIndicator(
                            progress = { AerixModpackInstaller.progressFraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            AerixModpackInstaller.statusHeadline.ifBlank { "Installing modpack…" },
                            color = AerixSurface.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    AerixModpackInstaller.lastError?.let { error ->
                        Text(error, color = AerixSurface.danger, style = MaterialTheme.typography.bodySmall)
                    }
                    if (importError != null) {
                        Text(importError ?: "", color = AerixSurface.danger, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = {
                                if (!AerixModpackInstaller.isInstalling) {
                                    archive.delete()
                                    pendingArchive = null
                                    archiveInfo = null
                                }
                            },
                            enabled = !AerixModpackInstaller.isInstalling
                        ) { Text("Cancel") }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                scope.launch {
                                    AerixModpackInstaller.installLocalArchive(
                                        context = context,
                                        archive = archive,
                                        packName = packName,
                                        selectedGameVersion = selectedGameVersion
                                    )
                                    if (AerixModpackInstaller.lastError == null &&
                                        AerixModpackInstaller.installedInstance != null
                                    ) {
                                        PojavInstanceBridge.reload()
                                        pendingArchive = null
                                        archiveInfo = null
                                        navigate(LauncherSection.LIBRARY)
                                    }
                                }
                            },
                            enabled = !AerixModpackInstaller.isInstalling &&
                                packName.isNotBlank() && selectedGameVersion in info.gameVersions,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AerixThemeManager.currentAccent(),
                                contentColor = AerixSurface.onAccent
                            )
                        ) {
                            Text(if (AerixModpackInstaller.isInstalling) "Installing…" else "Import & Install")
                        }
                    }
                }
            }
        }
    }
}

/** FahimNodes modpack page: no legacy catalogue cards, just the next-pack slot and local ZIP import. */
@Composable
private fun ModpackFolders(
    packs: List<AerixModpack>,
    isLoading: Boolean,
    catalogueError: String?,
    isBusy: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenPack: (AerixModpack) -> Unit,
    onUpload: () -> Unit,
    onClearError: () -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "FROM FAHIMNODES TEAM",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Modpacks",
                    color = AerixSurface.textPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Browse available modpacks, choose a Minecraft version, and install it as a separate playable profile.",
                    color = AerixSurface.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            when {
                isLoading -> LoadingCard()
                catalogueError != null -> CatalogueErrorCard(catalogueError, onRetry)
                packs.isEmpty() -> CatalogueErrorCard("No modpacks are available right now.", onRetry)
                else -> {
                    Text(
                        "AVAILABLE MODPACKS",
                        color = AerixSurface.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    packs.chunked(2).forEach { rowPacks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowPacks.forEach { pack ->
                                Box(Modifier.weight(1f)) {
                                    ModpackFolder(pack) { onOpenPack(pack) }
                                }
                            }
                            if (rowPacks.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f).clickable(enabled = !isBusy, onClick = onUpload),
                    shape = RoundedCornerShape(20.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).background(accent.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.aerix_ic_add),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            if (isBusy) "READING ZIP…" else "UPLOAD MODPACK",
                            color = AerixSurface.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Choose a Modrinth .mrpack, CurseForge ZIP, or FN instance export.",
                            color = AerixSurface.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (isBusy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Reading your modpack archive…", color = AerixSurface.textSecondary)
            }
            if (error != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AerixSurface.panel
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error, color = AerixSurface.danger, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onClearError) { Text("Dismiss") }
                    }
                }
            }
            Text(
                "Imported packs are installed into their own profile; existing worlds and mod folders are left untouched.",
                color = AerixSurface.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** One pack, drawn as a folder: the artwork the pack ships, its name, and what runs it. */
@Composable
private fun ModpackFolder(pack: AerixModpack, onClick: () -> Unit) {
    val accent = AerixThemeManager.currentAccent()
    val artwork = rememberPackArtwork(pack)
    val versions = pack.offeredVersions
    val versionLine = when {
        versions.size > 1 -> "${versions.size} versions"
        else -> listOfNotNull(
            versions.firstOrNull()?.mcVersion?.takeIf { it.isNotBlank() }?.let { "Minecraft $it" },
            pack.loader.takeIf { it.isNotBlank() }?.let { it.replaceFirstChar { c -> c.uppercase() } }
        ).joinToString(" · ")
    }
    val installingThis = AerixModpackInstaller.isInstalling &&
        AerixModpackInstaller.installingName == pack.name

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AerixSurface.panel,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.14f), AerixSurface.panel)))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box {
                AerixImageWell(
                    image = artwork,
                    fallback = R.drawable.aerix_ic_folder_filled,
                    size = 60.dp,
                    radius = 16.dp
                )
                // A folder tab on top of the artwork: the tile should read as something that
                // opens, not as a wall of cards.
                Icon(
                    painter = painterResource(R.drawable.aerix_ic_folder_filled),
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.BottomEnd).size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    pack.name,
                    color = AerixSurface.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (versionLine.isNotEmpty()) {
                    Text(versionLine, color = accent, fontSize = 11.sp, maxLines = 1)
                }
                if (installingThis) {
                    Text("Installing…", color = AerixSurface.textSecondary, fontSize = 11.sp)
                } else {
                    val bytes = versions.firstOrNull { it.sizeBytes > 0 }?.sizeBytes ?: 0L
                    Text(
                        if (bytes > 0) "${versions.size} pack${if (versions.size == 1) "" else "s"} · ${formatSize(bytes)}"
                        else "Open to install",
                        color = AerixSurface.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/** The reserved tile: space held for the packs that are still being built. */
@Composable
private fun ComingSoonFolder() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AerixSurface.panel.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                Modifier.size(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.aerix_ic_package_2_outlined),
                    contentDescription = null,
                    tint = AerixSurface.textSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "More packs coming",
                    color = AerixSurface.textSecondary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    "The next Team Aerix pack lands here.",
                    color = AerixSurface.textSecondary.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 * A pack's own page: artwork, what it is, and the build to install.
 *
 * The version list is the point of this screen. Every build the catalogue offers is shown, the
 * first one is preselected, and the button names the choice, so pressing it is never a guess.
 */
@Composable
private fun ModpackPage(
    pack: AerixModpack,
    onBack: () -> Unit,
    navigate: (LauncherSection) -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val artwork = rememberPackArtwork(pack)
    val versions = pack.offeredVersions

    var selectedFile by remember(pack.id) { mutableStateOf(versions.first().file) }
    val selected = versions.firstOrNull { it.file == selectedFile } ?: versions.first()
    val fastClientBuild = FastClientInstaller.builds.firstOrNull { it.minecraft == selected.mcVersion }
    val supportsAerixClient = selected.mcVersion in ClientVersions.RELEASES

    var showInstallChoice by remember(pack.id, selected.file) { mutableStateOf(false) }
    var isAttachingClient by remember { mutableStateOf(false) }
    var attachHeadline by remember { mutableStateOf("") }
    var attachSummary by remember { mutableStateOf<String?>(null) }
    var attachError by remember { mutableStateOf<String?>(null) }

    val installingThis = AerixModpackInstaller.isInstalling &&
        AerixModpackInstaller.installingName == pack.name
    val busyHere = installingThis || isAttachingClient
    val busyAny = AerixModpackInstaller.isInstalling || isAttachingClient
    val liveProgress = when {
        installingThis -> AerixModpackInstaller.progressFraction
        isAttachingClient -> FastClientInstaller.progress.coerceIn(0f, 1f)
        else -> 0f
    }
    val installedThis = !busyAny &&
        AerixModpackInstaller.installedInstance?.name == pack.name

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight()
                .padding(horizontal = 18.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("‹  Our modpacks", color = accent, fontWeight = FontWeight.SemiBold)
                }
            }

            val scroll = rememberScrollState()
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scroll)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero: the pack's own artwork, large, because that is what the folder promised.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compact = maxWidth < 400.dp
                    val header: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                pack.name,
                                color = AerixSurface.textPrimary,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (pack.summary.isNotBlank()) {
                                Text(
                                    pack.summary,
                                    color = AerixSurface.textSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    if (compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            AerixImageWell(artwork, R.drawable.aerix_ic_folder_filled, 76.dp, radius = 18.dp)
                            header()
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AerixImageWell(artwork, R.drawable.aerix_ic_folder_filled, 92.dp, radius = 20.dp)
                            Box(Modifier.weight(1f)) { header() }
                        }
                    }
                }

                HorizontalDivider(color = AerixSurface.borderSoft)

                Text(
                    if (versions.size > 1) "Choose a Minecraft version" else "What you get",
                    color = AerixSurface.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                versions.forEach { version ->
                    VersionRow(
                        version = version,
                        selected = version.file == selected.file,
                        enabled = !busyAny,
                        onSelect = { selectedFile = version.file }
                    )
                }

                if (busyHere) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isAttachingClient && FastClientInstaller.installingVersion == null) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = accent,
                                trackColor = AerixSurface.panelTrack
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { liveProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = accent,
                                trackColor = AerixSurface.panelTrack
                            )
                        }
                        Text(
                            if (isAttachingClient) attachHeadline.ifBlank { "Adding client…" }
                            else AerixModpackInstaller.statusHeadline.ifBlank { "Installing…" },
                            style = MaterialTheme.typography.bodySmall,
                            color = AerixSurface.textSecondary
                        )
                    }
                }

                val displayError = attachError ?: AerixModpackInstaller.lastError
                if (displayError != null) {
                    Text(
                        displayError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AerixSurface.danger
                    )
                }

                if (!busyHere && attachSummary != null) {
                    Text(
                        attachSummary ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = AerixSurface.textSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (fastClientBuild != null || supportsAerixClient) {
                                showInstallChoice = true
                            } else {
                                attachSummary = null
                                attachError = null
                                scope.launch {
                                    AerixModpackInstaller.install(context, pack, selected)
                                    PojavInstanceBridge.reload()
                                }
                            }
                        },
                        enabled = !busyAny,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = AerixSurface.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
                    ) {
                        if (busyHere) {
                            CircularProgressIndicator(
                                Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = AerixSurface.onAccent
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Installing…")
                        } else {
                            Text("Download & play")
                        }
                    }
                    if (selected.sizeBytes > 0) {
                        Text(
                            formatSize(selected.sizeBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = AerixSurface.textSecondary
                        )
                    }
                }

                if (installedThis) {
                    TextButton(onClick = { navigate(LauncherSection.LIBRARY) }) {
                        Text("Installed - open your library", color = accent)
                    }
                }

            Text(
                    "The pack installs into its own instance, so it cannot collide with " +
                        "another pack's mods. Deleting the instance from the library removes it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AerixSurface.textSecondary
                )
            }
        }
    }

    if (showInstallChoice) {
        Dialog(onDismissRequest = { if (!busyAny) showInstallChoice = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AerixSurface.panel
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Install ${pack.name}?",
                        color = AerixSurface.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Minecraft ${selected.mcVersion} · Choose whether to install the modpack " +
                            "on its own or together with a matching Minecraft ${selected.mcVersion} client.",
                        color = AerixSurface.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            showInstallChoice = false
                            attachSummary = null
                            attachError = null
                            scope.launch {
                                AerixModpackInstaller.install(context, pack, selected)
                                PojavInstanceBridge.reload()
                            }
                        },
                        enabled = !busyAny,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = AerixSurface.onAccent
                        )
                    ) {
                        Text("Install modpack only (${selected.mcVersion})")
                    }
                    if (fastClientBuild != null) {
                        Button(
                            onClick = {
                                showInstallChoice = false
                                attachSummary = null
                                attachError = null
                                scope.launch {
                                    AerixModpackInstaller.install(context, pack, selected)
                                    val created = AerixModpackInstaller.installedInstance
                                    if (created != null && AerixModpackInstaller.lastError == null) {
                                        isAttachingClient = true
                                        attachHeadline = "Adding FastClient ${fastClientBuild.minecraft}…"
                                        FastClientInstaller.installIntoInstance(context, created, fastClientBuild)
                                            .onSuccess { attachSummary = it }
                                            .onFailure { attachError = it.message ?: "Could not add FastClient" }
                                        Instances.setSelectedInstance(created)
                                        PojavInstanceBridge.reload()
                                        isAttachingClient = false
                                        attachHeadline = ""
                                    }
                                }
                            },
                            enabled = !busyAny,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.copy(alpha = 0.22f),
                                contentColor = AerixSurface.textPrimary
                            )
                        ) {
                            Text("Install with FastClient (${fastClientBuild.minecraft})")
                        }
                    }
                    if (supportsAerixClient) {
                        Button(
                            onClick = {
                                showInstallChoice = false
                                attachSummary = null
                                attachError = null
                                scope.launch {
                                    AerixModpackInstaller.install(context, pack, selected)
                                    val created = AerixModpackInstaller.installedInstance
                                    if (created != null && AerixModpackInstaller.lastError == null) {
                                        isAttachingClient = true
                                        attachHeadline = "Adding Aerix Client ${selected.mcVersion}…"
                                        AerixClientInstaller.updateOwnMods(context, created)
                                            .onSuccess { attachSummary = it }
                                            .onFailure { attachError = it.message ?: "Could not add Aerix Client" }
                                        Instances.setSelectedInstance(created)
                                        PojavInstanceBridge.reload()
                                        isAttachingClient = false
                                        attachHeadline = ""
                                    }
                                }
                            },
                            enabled = !busyAny,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.copy(alpha = 0.22f),
                                contentColor = AerixSurface.textPrimary
                            )
                        ) {
                            Text("Install with Aerix Client (${selected.mcVersion})")
                        }
                    }
                    TextButton(
                        onClick = { showInstallChoice = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancel", color = AerixSurface.textSecondary)
                    }
                }
            }
        }
    }
}

/** One selectable build: the Minecraft version, the loader, the size, and any note about it. */
@Composable
private fun VersionRow(
    version: AerixModpackVersion,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    val title = buildString {
        append(if (version.mcVersion.isNotBlank()) "Minecraft ${version.mcVersion}" else "Latest build")
        if (version.loader.isNotBlank()) {
            append(" · ")
            append(version.loader.replaceFirstChar { it.uppercase() })
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else AerixSurface.panel,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onSelect)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // A filled ring for the chosen build; the same affordance as a radio button without
            // borrowing the widget's own colours, which fight the pack artwork behind it.
            Box(
                Modifier
                    .size(18.dp)
                    .background(
                        if (selected) accent else AerixSurface.panelTrack,
                        RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        Modifier.size(7.dp).background(AerixSurface.onAccent, RoundedCornerShape(4.dp))
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    color = AerixSurface.textPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
                if (version.note.isNotBlank()) {
                    Text(version.note, color = AerixSurface.textSecondary, fontSize = 11.sp)
                }
            }
            if (version.sizeBytes > 0) {
                Text(
                    formatSize(version.sizeBytes),
                    color = AerixSurface.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/** Decoded pack artwork, keyed by URL; sized in kilobytes like the Discover cache. */
private val packArtworkCache = object : LruCache<String, ImageBitmap>(8 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        (value.width * value.height * 4 / 1024).coerceAtLeast(1)
}

/**
 * The pack's logo, downloaded from the first mirror that answers and kept between visits.
 *
 * Artwork is optional in the catalogue, so a pack without one simply keeps the folder mark - no
 * empty box, no placeholder frame.
 */
@Composable
private fun rememberPackArtwork(pack: AerixModpack): ImageBitmap? {
    val urls = remember(pack.id) { pack.iconUrls }
    val state = produceState(initialValue = urls.firstNotNullOfOrNull { packArtworkCache.get(it) }, urls) {
        if (value == null && urls.isNotEmpty()) value = downloadPackArtwork(urls)
    }
    return state.value
}

/** Fetches the first mirror that answers and decodes it; null when none do. */
private suspend fun downloadPackArtwork(urls: List<String>): ImageBitmap? {
    for (url in urls) {
        val bitmap = withContext(Dispatchers.IO) { decodeImage(url) }
        if (bitmap != null) {
            packArtworkCache.put(url, bitmap)
            return bitmap
        }
    }
    return null
}

private fun decodeImage(url: String): ImageBitmap? = runCatching {
    val bytes = ByteArrayOutputStream().also { DownloadUtils.download(url, it) }.toByteArray()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    // The tile draws at 60-92dp; a phone at 3x wants ~276px, and the mirror holds a 256px image,
    // so it is decoded whole rather than sampled down to mush.
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 256) sample *= 2
    BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample }
    )?.asImageBitmap()
}.getOrNull()

@Composable
private fun LoadingCard() {
    Surface(shape = RoundedCornerShape(22.dp), color = AerixSurface.panel) {
        Row(
            Modifier.fillMaxWidth().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            Text(
                "Reading the modpack catalogue…",
                style = MaterialTheme.typography.bodyMedium,
                color = AerixSurface.textSecondary
            )
        }
    }
}

@Composable
private fun CatalogueErrorCard(message: String, onRetry: () -> Unit) {
    val accent = AerixThemeManager.currentAccent()
    Surface(shape = RoundedCornerShape(22.dp), color = AerixSurface.panel) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.aerix_ic_archive_filled),
                    contentDescription = null,
                    tint = AerixSurface.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    "The modpack list could not be loaded",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AerixSurface.textPrimary
                )
            }
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = AerixSurface.textSecondary
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = AerixSurface.onAccent
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Try again")
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
