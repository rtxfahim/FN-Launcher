#!/usr/bin/env python3
"""Smoke checks for FN LAUNCHER local music library and in-game entry points."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
main = root / 'app_pojavlauncher/src/main'
music_dir = main / 'java/net/kdt/pojavlaunch/aerix/music'

for name in (
    'AerixMusicModels.kt',
    'AerixMusicStorage.kt',
    'AerixAudiusClient.kt',
    'AerixMusicDownloader.kt',
    'AerixMusicService.kt',
    'AerixMusicController.kt',
    'MusicArtworkImage.kt',
    'InGameMusicPanel.kt',
    'LocalMusicLibraryPanel.kt',
):
    assert (music_dir / name).is_file(), f'Missing {name}'

manifest = (main / 'AndroidManifest.xml').read_text()
assert 'FOREGROUND_SERVICE_MEDIA_PLAYBACK' in manifest
assert 'net.kdt.pojavlaunch.aerix.music.AerixMusicService' in manifest
assert 'mediaPlayback' in manifest

models = (music_dir / 'AerixMusicModels.kt').read_text()
for sort_mode in ('POPULAR', 'RELEVANCE', 'MOST_PLAYED', 'LETTERS'):
    assert sort_mode in models, sort_mode
for tab in ('SONGS', 'PLAYLISTS', 'DOWNLOADED', 'EXPORTED'):
    assert tab in models, tab

storage = (music_dir / 'AerixMusicStorage.kt').read_text()
assert 'musics' in storage
assert 'Exported Music' in storage
assert 'MusicPlaylist.ID_DOWNLOADED' in storage
assert 'MusicPlaylist.ID_EXPORTED' in storage

controller = (music_dir / 'AerixMusicController.kt').read_text()
assert 'selectedTab' in controller
assert 'searchQuery' in controller
assert 'soundCategory_music' in controller
assert 'AerixDiscordPresence.updateMusicState' in controller

# The launcher screen now delegates to the shared local-file library panel.
musics_screen = (main / 'java/net/kdt/pojavlaunch/aerix/ui/screens/MusicsScreen.kt').read_text()
assert 'LocalMusicLibraryPanel(' in musics_screen
assert 'AerixThemeManager.currentAccent()' in musics_screen
assert 'Modifier.fillMaxSize()' in musics_screen
assert 'Switch(' not in musics_screen

local_panel = (music_dir / 'LocalMusicLibraryPanel.kt').read_text()
for expected in (
    'FN MUSIC',
    'Your device · private music library',
    'Import music',
    'My Music',
    'Playlists',
    'Downloads',
    'PREV',
    'NEXT',
    '+ Create playlist',
    'Edit music details',
    'Song name',
    'Artist',
    'AerixMusicStorage.importLocalAudio',
    'AerixMusicStorage.renameLocalTrack',
    'playbackPositionMs',
    'does not upload your audio',
):
    assert expected in local_panel, expected
assert 'OpenMultipleDocuments()' in local_panel, 'Local library must support importing audio files'
assert 'Slider(' in local_panel, 'Local library must expose playback seeking'

artwork = (music_dir / 'MusicArtworkImage.kt').read_text()
assert 'remember(cacheKey)' in artwork and 'LaunchedEffect(cacheKey)' in artwork

service = (music_dir / 'AerixMusicService.kt').read_text()
assert 'ACTION_MUSIC_POSITION_TICK' in service
assert 'playbackPositionMs' in controller

in_game_panel = (music_dir / 'InGameMusicPanel.kt').read_text()
assert 'LocalMusicLibraryPanel(' in in_game_panel
assert 'SoundCloudBrowserHost(' in in_game_panel
assert 'visible: Boolean = true' in in_game_panel
assert 'visible = visible && showingOnline' in in_game_panel
assert 'modifier = if (visible && showingOnline)' in in_game_panel
assert 'onBack = null' in in_game_panel
assert 'Dialog(' not in in_game_panel

client_overlay = (main / 'java/net/kdt/pojavlaunch/aerix/client/AerixClientOverlayView.kt').read_text()
assert 'ClientMenuSubPage.MUSIC' in client_overlay
assert 'InGameMusicPanel(' in client_overlay
assert 'onClientModalVisibilityChanged' in client_overlay
assert 'dismissKeyboardIfShown' in client_overlay

game_menu = (main / 'java/net/kdt/pojavlaunch/aerix/ui/game/GameMenuScreen.kt').read_text()
assert 'GameMenuPage.MUSIC' in game_menu
assert 'InGameMusicPanel(' in game_menu

game_activity = (main / 'java/net/kdt/pojavlaunch/game/GameActivity.java').read_text()
assert 'onClientModalVisibilityChanged' in game_activity
assert 'mSuppressEscapeUntilMs' in game_activity
assert 'releasePointerCapture' in game_activity
assert 'onTrimMemory' in game_activity and 'clearMusicArtworkCache' in game_activity

game_view = (main / 'java/net/kdt/pojavlaunch/game/GameView.java').read_text()
assert 'if (mPendingCleanEncoderSurface != null || mSurfaceTee != null)' in game_view, \
    'RecordingSurfaceTee must stay lazy until clean recording is active'
java_runner = (main / 'java/net/kdt/pojavlaunch/utils/jre/JavaRunner.java').read_text()
assert 'setLowRamDevice' in java_runner and 'sLowRamDevice' in java_runner

discord = (main / 'java/net/kdt/pojavlaunch/aerix/discord/AerixDiscordPresence.kt').read_text()
assert 'updateMusicState' in discord
assert 'activeMusicLine' in discord
assert 'const val MUSICS' in discord
assert '"MUSICS" -> MUSICS' in discord

print('FN LAUNCHER local music + in-game overlay smoke checks passed')
