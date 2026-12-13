package net.kdt.pojavlaunch.aerix.music

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.theme.AerixSurface

private enum class LocalMusicTab { MY_MUSIC, PLAYLISTS, DOWNLOADED }

/** Local-only music library shared by the launcher and the in-game menu. */
@Composable
fun LocalMusicLibraryPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        AerixMusicController.attach(context)
        AerixMusicController.refreshLibrary(context)
    }

    var tab by remember { mutableStateOf(LocalMusicTab.MY_MUSIC) }
    var editingTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editArtist by remember { mutableStateOf("") }
    var addTrackToPlaylist by remember { mutableStateOf<MusicTrack?>(null) }
    var playlistName by remember { mutableStateOf("") }
    var creatingPlaylist by remember { mutableStateOf(false) }
    var openedPlaylistId by remember { mutableStateOf<String?>(null) }

    val tracks = AerixMusicController.exportedTracks
    val downloads = AerixMusicController.downloadedTracks
    val playlists = AerixMusicController.playlists.filterNot { it.isBuiltIn }
    val playback = AerixMusicController.playbackState
    val selectedPlaylist = playlists.firstOrNull { it.id == openedPlaylistId }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.count { AerixMusicStorage.importLocalAudio(context, it) }
                }
                AerixMusicController.refreshLibrary(context)
                Toast.makeText(
                    context,
                    if (imported == 1) "1 music file added" else "$imported music files added",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val durationMs = (playback.durationMs.takeIf { it > 0L }
        ?: ((playback.currentTrack?.durationSec ?: 0) * 1000L)).coerceAtLeast(1L)
    var seekFraction by remember(playback.currentTrack?.id) { mutableStateOf<Float?>(null) }
    val progress = seekFraction ?: (AerixMusicController.playbackPositionMs.toFloat() / durationMs).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AerixSurface.panel,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        TextButton(onClick = onBack) { Text("‹ Back", color = accent) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("FN MUSIC", color = AerixSurface.textPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Text("Your device · private music library", color = AerixSurface.textSecondary, fontSize = 10.sp)
                    }
                    Button(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))
                    ) {
                        Icon(painterResource(R.drawable.aerix_ic_upload), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("Import music", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AerixSurface.panelRaised.copy(alpha = 0.62f),
                border = androidx.compose.foundation.BorderStroke(1.dp, AerixSurface.borderSoft)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        playback.currentTrack?.title ?: "Nothing playing yet",
                        color = AerixSurface.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        playback.currentTrack?.artist ?: "Import an audio file to start your library",
                        color = AerixSurface.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    androidx.compose.material3.Slider(
                        value = progress,
                        enabled = playback.currentTrack != null,
                        onValueChange = { seekFraction = it },
                        onValueChangeFinished = {
                            val target = ((seekFraction ?: progress) * durationMs).toLong()
                            seekFraction = null
                            AerixMusicController.seekTo(context, target)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { AerixMusicController.previousTrack(context) }) {
                            Text("PREV", color = if (playback.currentTrack != null) accent else AerixSurface.textMuted)
                        }
                        Button(
                            onClick = {
                                if (playback.currentTrack != null) AerixMusicController.togglePlayPause(context)
                            },
                            enabled = playback.currentTrack != null,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))
                        ) {
                            Text(if (playback.isPlaying) "PAUSE" else "PLAY", fontWeight = FontWeight.Black)
                        }
                        TextButton(onClick = { AerixMusicController.nextTrack(context) }) {
                            Text("NEXT", color = if (playback.currentTrack != null) accent else AerixSurface.textMuted)
                        }
                    }
                    if (playback.error != null) {
                        Text(playback.error!!, color = AerixSurface.danger, fontSize = 10.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    LocalMusicTab.MY_MUSIC to "My Music (${tracks.size})",
                    LocalMusicTab.PLAYLISTS to "Playlists (${playlists.size})",
                    LocalMusicTab.DOWNLOADED to "Downloads (${downloads.size})"
                ).forEach { (key, label) ->
                    val selected = tab == key
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.23f) else AerixSurface.panel,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) accent else AerixSurface.borderSoft),
                        onClick = { tab = key; openedPlaylistId = null }
                    ) {
                        Text(label, color = if (selected) AerixSurface.textPrimary else AerixSurface.textSecondary,
                            fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    LocalMusicTab.MY_MUSIC -> {
                        if (tracks.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Your music library is empty", color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold)
                                    Text("Import MP3, M4A, AAC, OGG, FLAC, WAV or OPUS files from your device.",
                                        color = AerixSurface.textSecondary, fontSize = 11.sp)
                                    Button(onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))) {
                                        Text("Choose audio files")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(tracks, key = { it.id }) { track ->
                                    LocalMusicTrackRow(
                                        track = track,
                                        isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                                        accent = accent,
                                        onPlay = {
                                            val library = MusicPlaylist(MusicPlaylist.ID_EXPORTED, "My Music", tracks, true)
                                            AerixMusicController.playTrack(context, track, tracks, library)
                                        },
                                        onEdit = {
                                            editingTrack = track
                                            editTitle = track.title
                                            editArtist = track.artist
                                        },
                                        onAdd = {
                                            addTrackToPlaylist = track
                                            creatingPlaylist = false
                                            playlistName = ""
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LocalMusicTab.PLAYLISTS -> {
                        if (selectedPlaylist != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { openedPlaylistId = null }) { Text("‹ Back", color = accent) }
                                    Text(selectedPlaylist.name, color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (selectedPlaylist.tracks.isNotEmpty()) TextButton(onClick = {
                                        AerixMusicController.playPlaylist(context, selectedPlaylist)
                                    }) { Text("Play all", color = accent) }
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    items(selectedPlaylist.tracks, key = { it.id }) { track ->
                                        LocalMusicTrackRow(
                                            track = track,
                                            isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                                            accent = accent,
                                            onPlay = { AerixMusicController.playPlaylist(context, selectedPlaylist,
                                                selectedPlaylist.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)) },
                                            onEdit = {
                                                editingTrack = track
                                                editTitle = track.title
                                                editArtist = track.artist
                                            },
                                            onAdd = { addTrackToPlaylist = track; creatingPlaylist = false }
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { creatingPlaylist = true; playlistName = ""; addTrackToPlaylist = null },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))
                                ) { Text("+ Create playlist") }
                                if (playlists.isEmpty()) {
                                    Text("Make a playlist, then add songs from My Music.", color = AerixSurface.textSecondary, fontSize = 11.sp)
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(playlists, key = { it.id }) { playlist ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = AerixSurface.panel,
                                                border = androidx.compose.foundation.BorderStroke(1.dp, AerixSurface.borderSoft),
                                                onClick = { openedPlaylistId = playlist.id }
                                            ) {
                                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(Modifier.weight(1f)) {
                                                        Text(playlist.name, color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold)
                                                        Text("${playlist.tracks.size} songs", color = AerixSurface.textSecondary, fontSize = 10.sp)
                                                    }
                                                    Text("OPEN ›", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LocalMusicTab.DOWNLOADED -> {
                        if (downloads.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No downloaded tracks yet. Import files into My Music to play them offline.",
                                    color = AerixSurface.textSecondary, fontSize = 11.sp)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(downloads, key = { it.id }) { track ->
                                    LocalMusicTrackRow(
                                        track = track,
                                        isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                                        accent = accent,
                                        onPlay = {
                                            val list = downloads
                                            val library = MusicPlaylist(MusicPlaylist.ID_DOWNLOADED, "Downloads", list, true)
                                            AerixMusicController.playTrack(context, track, list, library)
                                        },
                                        onEdit = {
                                            editingTrack = track
                                            editTitle = track.title
                                            editArtist = track.artist
                                        },
                                        onAdd = { addTrackToPlaylist = track; creatingPlaylist = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text("Imported files stay on this device. FN LAUNCHER does not upload your audio to a music service.",
                color = AerixSurface.textMuted, fontSize = 9.sp)
        }

        if (editingTrack != null || addTrackToPlaylist != null || creatingPlaylist) {
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000)).padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                    shape = RoundedCornerShape(18.dp),
                    color = AerixSurface.panelRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        when {
                            editingTrack != null -> {
                                Text("Edit music details", color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = editTitle, onValueChange = { editTitle = it.take(100) },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Song name") })
                                OutlinedTextField(value = editArtist, onValueChange = { editArtist = it.take(80) },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Artist") })
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { editingTrack = null }) { Text("Cancel", color = AerixSurface.textSecondary) }
                                    Button(onClick = {
                                        val target = editingTrack ?: return@Button
                                        scope.launch(Dispatchers.IO) {
                                            val ok = AerixMusicStorage.renameLocalTrack(context, target.id, editTitle, editArtist)
                                            withContext(Dispatchers.Main) {
                                                editingTrack = null
                                                AerixMusicController.refreshLibrary(context)
                                                Toast.makeText(context, if (ok) "Music details updated" else "Could not update song name",
                                                    Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))) {
                                        Text("Save")
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    if (creatingPlaylist) "Create playlist" else "Add to playlist",
                                    color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold
                                )
                                if (creatingPlaylist || playlists.isEmpty()) {
                                    OutlinedTextField(value = playlistName, onValueChange = { playlistName = it.take(60) },
                                        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Playlist name") })
                                }
                                if (!creatingPlaylist && playlists.isNotEmpty()) {
                                    Text("Choose a playlist", color = AerixSurface.textSecondary, fontSize = 11.sp)
                                    playlists.forEach { playlist ->
                                        TextButton(onClick = {
                                            addTrackToPlaylist?.let { AerixMusicController.addTrackToPlaylist(context, playlist.id, it) }
                                            addTrackToPlaylist = null
                                            AerixMusicController.refreshLibrary(context)
                                        }) { Text(playlist.name, color = accent) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = {
                                        creatingPlaylist = false
                                        addTrackToPlaylist = null
                                    }) { Text("Cancel", color = AerixSurface.textSecondary) }
                                    if (creatingPlaylist || playlists.isEmpty()) {
                                        Button(onClick = {
                                            val created = AerixMusicController.createPlaylistAndAdd(
                                                context, playlistName.ifBlank { "My Playlist" }, addTrackToPlaylist
                                            )
                                            creatingPlaylist = false
                                            addTrackToPlaylist = null
                                            AerixMusicController.refreshLibrary(context)
                                            Toast.makeText(context, "Playlist ${created.name} created", Toast.LENGTH_SHORT).show()
                                        }, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF241306))) {
                                            Text("Create")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalMusicTrackRow(
    track: MusicTrack,
    isPlaying: Boolean,
    accent: Color,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onAdd: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isPlaying) accent.copy(alpha = 0.15f) else AerixSurface.panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isPlaying) accent.copy(alpha = 0.6f) else AerixSurface.borderSoft)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.20f), modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("♫", color = accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f).clickable(onClick = onPlay)) {
                Text(track.title, color = AerixSurface.textPrimary, fontWeight = FontWeight.Bold,
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} · ${formatDuration(track.durationSec)}", color = AerixSurface.textSecondary,
                    fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onEdit) { Text("Edit", color = accent, fontSize = 10.sp) }
            TextButton(onClick = onAdd) { Text("+", color = accent, fontSize = 17.sp) }
            TextButton(onClick = onPlay) { Text(if (isPlaying) "Ⅱ" else "▶", color = accent, fontSize = 14.sp) }
        }
    }
}
