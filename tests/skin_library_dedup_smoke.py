#!/usr/bin/env python3
"""Regression checks for the Home account switcher and saved-skin history deduplication."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch"

home = (JAVA / "aerix/ui/screens/HomeScreen.kt").read_text()
hero = home.split("private fun FnHomeHero(", 1)[1].split("private fun HomeCharacterStage(", 1)[0]
switcher = home.split("private fun HomeAccountSwitcher(", 1)[1].split("@Composable", 1)[0]

# Account switcher belongs in the top header; the character heading is only the username.
header = home.split("private fun FahimNodesHomeDashboard(", 1)[1].split("private fun HomeTopAction(", 1)[0]
assert "HomeAccountSwitcher(" in header
assert 'account?.username ?: "ACCOUNT"' in switcher
assert "image = account?.face" in switcher
assert "image = savedAccount.face" in switcher
assert "PojavAccountBridge.accounts.forEach { savedAccount ->" in switcher
assert "PojavAccountBridge.select(savedAccount)" in switcher
assert 'Text("+ Add Account")' in switcher
assert 'AerixNav.navigate(LauncherSection.ADD_ACCOUNT)' in switcher
assert 'Text(\n                account?.username ?: "Player",' in hero
assert "showAccountMenu" not in hero
assert "AerixImageWell(" not in hero.split("AerixSkinPreview3D(", 1)[0]

bridge = (JAVA / "aerix/bridge/PojavAccountBridge.kt").read_text()
assert "private fun skinLibraryHash(file: File): String?" in bridge
assert "private fun saveSkinToLibrary(name: String, bytes: ByteArray): File" in bridge
assert "val identical = orderedFiles.firstOrNull { skinLibraryHash(it) == incomingHash }" in bridge
assert "val existing = identical ?: sameName" in bridge
online = bridge.split("fun equipOnlineSkin(", 1)[1].split("private fun downloadBytesFollowingRedirects", 1)[0]
assert "saveSkinToLibrary(skinName, finalBytes)" in online
assert "savedSkin.nameWithoutExtension" in online
uri = bridge.split("fun equipSkinFromUri(", 1)[1].split("fun equipSkinPreset(", 1)[0]
assert "saveSkinToLibrary(displayName, bytes)" in uri

history = bridge.split("fun loadSavedSkinPresets(", 1)[1].split("private fun decodeBodyPreview", 1)[0]
assert "seenSkinNames" in history
assert "seenSkinHashes" in history
assert "!seenSkinNames.add(stem.lowercase())" in history
assert "!seenSkinHashes.add(hash)" in history

accounts = (JAVA / "aerix/ui/screens/AccountsScreen.kt").read_text()
panel = accounts.split("private fun MiraiSkinLibraryPanel(", 1)[1].split("private fun MiraiSkinLibraryCard(", 1)[0]
assert "val savedNames = savedPresets.map { it.name.trim().lowercase() }.toSet()" in panel
assert "defaultMcSkinEntries.filterNot { it.name.trim().lowercase() in savedNames }" in panel

print("Home account switcher placement and saved skin history dedup smoke passed")
