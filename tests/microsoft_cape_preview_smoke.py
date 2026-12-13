"""Smoke checks for Microsoft-owned cape thumbnails and character preview."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app_pojavlauncher/src/main/java/net/kdt/pojavlaunch/aerix"

bridge = (APP / "bridge/PojavAccountBridge.kt").read_text()
accounts = (APP / "ui/screens/AccountsScreen.kt").read_text()
player_skin = (APP / "components/AerixPlayerSkin.kt").read_text()

assert "private fun loadOwnedCapePreview(account: Account, capeId: String, imageUrl: String)" in bridge
assert 'parsed.host.equals("textures.minecraft.net", ignoreCase = true)' in bridge
assert 'parsed.scheme in listOf("http", "https")' in bridge
assert '"https://textures.minecraft.net$texturePath"' in bridge
assert "ownedCapePreviewFile(account, capeId)" in bridge
assert "cacheFile.writeBytes(raw)" in bridge
assert "val preview = loadOwnedCapePreview(account.source, id, url)" in bridge
assert "showOfficialCape = account.authType == AuthType.MICROSOFT" in accounts
assert "bitmap = cape.preview" in accounts
assert "Modifier.size(width = 76.dp, height = 48.dp)" in accounts
assert "PojavAccountBridge.resolveCapeBytes(account, includeOfficial = showOfficialCape)" in player_skin
assert "playerSkin.loadCapeBytes(capeBytes)" in player_skin

print("Microsoft owned-cape thumbnails and 3D wardrobe preview are wired")
