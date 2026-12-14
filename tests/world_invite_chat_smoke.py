from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'app_pojavlauncher/src/main/java/net/kdt/pojavlaunch'
menu = (root / 'aerix/ui/game/GameMenuScreen.kt').read_text()
world = (root / 'aerix/ui/game/GameWorldSharingScreen.kt').read_text()
social = (root / 'aerix/ui/game/GameSocialsScreen.kt').read_text()
chat = (root / 'aerix/ui/screens/SocialChatViews.kt').read_text()
client = (root / 'aerix/client/AerixClientOverlayView.kt').read_text()
clipboard = (root / 'game/platform/clipboard/AndroidClipboard.java').read_text()
platform = (root / 'game/platform/Platform.java').read_text()
# In-game socials are opened from the main menu and receive the explicit
# recipient-selection state. The current UI opens normal chat mode from its menu.
assert 'var page by remember { mutableStateOf(GameMenuPage.MAIN) }' in menu
assert 'var choosingInviteRecipient by remember { mutableStateOf(false) }' in menu
assert 'GameMenuPage.SOCIALS -> Box' in menu
assert 'chooseInviteRecipient = choosingInviteRecipient' in menu
assert 'onOpenSocials = { choosingInviteRecipient = false; page = GameMenuPage.SOCIALS }' in menu
assert 'var choosingInviteRecipient by remember { mutableStateOf(false) }' in client
assert 'chooseInviteRecipient = choosingInviteRecipient' in client
assert 'onOpenSocials = { choosingInviteRecipient = false; onChangeSubPage(ClientMenuSubPage.SOCIALS) }' in client
# The world-share screen copies the generated address or opens Android's share sheet.
assert 'Text("Copy address")' in world and 'ClipData.newPlainText("Minecraft world address", value)' in world
assert 'Text("Invite / Share")' in world and 'Intent.createChooser(intent, "Share world address")' in world
assert 'Direct Connection' in world
assert 'if (offset < size) return null' in world and 'discardLine = true' in world
# Recipient-selection mode avoids auto-selecting a friend or party; normal chat allows selection.
assert 'if (chooseInviteRecipient) null' in social
assert '!chooseInviteRecipient && selectedPartyId == null' in social
assert 'selectedFriendId = friend.id' in social
# Chat messages can expose a detected world address and offer copy actions without sending automatically.
assert 'Copy message' in chat and 'ClipData.newPlainText("FN message", msg.body)' in chat
assert 'WorldSharePolicy.isJoinAddress(msg.body.trim())' in chat
assert 'ClipData.newPlainText("Minecraft world address", address)' in chat
assert 'Direct Connection' in chat and 'AppCompatEditText' in chat
assert 'ClipboardManager' in clipboard and 'setPrimaryClip(ClipData.newPlainText("MJ Paste", content))' in clipboard
assert 'GLFW.setClipboardImpl(mClipboard)' in platform and 'SDLActivity.setClipboard(mClipboard)' in platform
# Opening chat or copying must never send a message for the user.
assert 'sendMessage' not in world and 'sendDirectMessage' not in world
print('World invite chat wiring smoke test passed')print('World invite chat wiring smoke test passed')
