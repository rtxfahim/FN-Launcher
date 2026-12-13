#!/usr/bin/env python3
"""Static guardrails for local Microsoft account token storage and silent session refresh."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "app_pojavlauncher/src/main"

account = (BASE / "java/net/kdt/pojavlaunch/authenticator/accounts/Account.java").read_text()
accounts = (BASE / "java/net/kdt/pojavlaunch/authenticator/accounts/Accounts.java").read_text()
crypto = (BASE / "java/net/kdt/pojavlaunch/authenticator/accounts/AccountTokenCrypto.java").read_text()
microsoft = (BASE / "java/net/kdt/pojavlaunch/authenticator/impl/MicrosoftBackgroundLogin.java").read_text()
ms_fragment = (BASE / "java/net/kdt/pojavlaunch/fragments/MicrosoftLoginFragment.java").read_text()
common = (BASE / "java/net/kdt/pojavlaunch/authenticator/impl/CommonLoginUtils.java").read_text()
manifest = (BASE / "AndroidManifest.xml").read_text()
bridge = (BASE / "java/net/kdt/pojavlaunch/aerix/bridge/PojavAccountBridge.kt").read_text()
launch = (BASE / "java/net/kdt/pojavlaunch/aerix/bridge/PojavLaunchBridge.kt").read_text()

assert "AccountTokenCrypto.encryptForStorage(accessToken)" in account
assert "AccountTokenCrypto.encryptForStorage(refreshToken)" in account
assert "AccountTokenCrypto.decryptFromStorage(storedAccessToken)" in account
assert "AccountTokenCrypto.decryptFromStorage(storedRefreshToken)" in account
assert "AccountTokenCrypto.needsEncryption" in account
assert "Account.loadFromFile(source)" in accounts

assert '"AndroidKeyStore"' in crypto
assert '"AES/GCM/NoPadding"' in crypto
assert "setRandomizedEncryptionRequired(true)" in crypto
assert "fnenc:v1:" in crypto

# Microsoft OAuth/Xbox/Minecraft credentials and token-bearing HTTP bodies must not reach Logcat.
for forbidden in (
    "authCode=", "Xbl Token", "Xbl Xsts", "MC token:",
    'Log.i("MicroAuth", req)', 'Log.i("MicrosoftLogin","profile:"'
):
    assert forbidden not in microsoft, forbidden
assert "Log." not in microsoft
assert "msRefreshToken = code;" in microsoft
assert '"redirect_url", "https://login.live.com/oauth20_desktop.srf"' in microsoft
assert '&redirect_url=https%3A%2F%2Flogin.live.com%2Foauth20_desktop.srf' in ms_fragment
assert "redirect_uri" not in microsoft and "redirect_uri" not in ms_fragment
# The legacy Microsoft Xbox Live client returns through the ms-xal callback. Capture it through
# both WebView callback overloads so modern Android builds do not miss the navigation.
webview_completion = (BASE / "java/net/kdt/pojavlaunch/fragments/WebViewCompletionFragment.java").read_text()
oauth_fragment = (BASE / "java/net/kdt/pojavlaunch/fragments/OAuthFragment.java").read_text()
assert 'super("ms-xal-00000000402b5328"' in ms_fragment
assert "shouldOverrideUrlLoading(WebView view, WebResourceRequest request)" in webview_completion
assert "shouldOverrideUrlLoading(WebView view, String url)" in webview_completion
assert "uri.getQueryParameter(QUERY_OAUTH_CODE)" in oauth_fragment
assert "fetchOwnedItems(token);" in microsoft and "checkProfile(token);" in microsoft
assert "doesOwnGame = true;" in microsoft
assert "Tools.read(conn.getErrorStream())" not in common

# Account files live under the app's private files directory; Android backup is disabled so
# encrypted ciphertext is not copied to a cloud backup without its device-bound Keystore key.
assert 'android:allowBackup="false"' in manifest

# Selecting/opening the launcher refreshes expired sessions with the stored refresh token;
# the normal launch path does not request a fresh interactive login.
assert "System.currentTimeMillis() > refreshed.expiresAt" in bridge
assert "authType.createAuth().refreshAccount(this, refreshed)" in bridge
# Skin uploads and owned-cape management reuse the saved Microsoft session.
assert '"/minecraft/profile/skins"' in bridge
assert '"/minecraft/profile/capes/active"' in bridge
assert "fun loadOwnedCapes(" in bridge and "fun equipOwnedCape(" in bridge
assert "uploadMicrosoftSkin(freshAccount" in bridge
assert "fun freshMicrosoftAccount(" in bridge
# PLAY refreshes expired Microsoft/Ely.by/Aerix sessions before starting Minecraft.
assert "accountRefreshPending" in launch
assert "authType.requiresLogin()" in launch
assert "account.expiresAt > System.currentTimeMillis() + 60_000" in launch
assert "authType.createAuth().refreshAccount" in launch
assert "fireAfterAuth(activity)" in launch
# The Aerix linked-owner check remains enforced; offline accounts bypass network auth.
assert "SocialBackend.myUserId() == refreshed.aerixOwnerId" in launch
assert "isAerixAccount" in launch

print("Microsoft account tokens are device-encrypted, auth token logging is blocked, and sessions refresh silently.")
