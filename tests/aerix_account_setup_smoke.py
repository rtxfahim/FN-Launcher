#!/usr/bin/env python3
"""Wiring checks for the launcher account page and the browser PKCE handoff."""
from pathlib import Path
root = Path(__file__).resolve().parents[1] / 'app_pojavlauncher/src/main/java/net/kdt/pojavlaunch'
home = (root/'aerix/ui/screens/HomeScreen.kt').read_text()
page = (root/'aerix/ui/screens/AerixAccountSetupScreen.kt').read_text()
cosmetics = (root/'aerix/ui/screens/SocialProfileScreen.kt').read_text()
nav = (root/'aerix/ui/AerixLauncherScreen.kt').read_text()
backend = (root/'aerix/social/SocialBackend.kt').read_text()
assert 'HomeTopAction("ACCOUNT", R.drawable.aerix_ic_person_outlined, accent, actions.accounts)' in home
assert 'HomeAccountSwitcher(' in home
assert 'HomeAccountSwitcher(' in home.split('FnHomeHero(', 1)[0]
assert 'image = account?.face' in home and 'image = savedAccount.face' in home
assert 'account?.username ?: "ACCOUNT"' in home
hero = home.split('private fun FnHomeHero(', 1)[1]
hero = hero.split('private fun HomeCharacterStage(', 1)[0]
assert 'account?.username ?: "Player"' in hero
assert 'showAccountMenu' not in hero
assert 'PojavAccountBridge.accounts.forEach { savedAccount ->' in home
assert 'PojavAccountBridge.select(savedAccount)' in home
assert 'Text("+ Add Account")' in home
assert 'AerixNav.navigate(LauncherSection.ADD_ACCOUNT)' in home
assert 'ADD ACCOUNT' not in home and 'ADD YOUR MINECRAFT ACCOUNT' not in home and 'ADD MINECRAFT ACCOUNT' not in home

account_page = (root/'aerix/ui/screens/AccountsScreen.kt').read_text()
pill_section = account_page.split('// Keep one entry point here; the Add Account screen owns the sign-in methods.', 1)[1].split('// 2. Accounts list', 1)[0]
assert pill_section.count('MiraiTopAccountPill(') == 1
assert 'text = "Add Account"' in pill_section
assert 'text = "Microsoft"' not in pill_section
assert 'text = "Offline"' not in pill_section
assert 'text = "Auth Server"' not in pill_section
assert 'text = "Equip Cape"' not in pill_section

servers = (root/'aerix/servers/SavedServers.kt').read_text()
assert 'DEFAULT_SERVER_NAME = "try [RXT NETWORK]"' in servers
assert 'DEFAULT_SERVER_ADDRESS = "play.rxtsmp.top"' in servers
assert 'fun ensureDefaultForInstance' in servers
assert 'Account setup' in page and 'Microsoft Minecraft account' in page
assert 'LauncherSection.AERIX_ACCOUNT -> AerixAccountSetupScreen' in nav
accounts = (root/'authenticator/accounts/Accounts.java').read_text()
assert 'boolean selectedAccountFound = false' in accounts
assert 'if (!accounts.isEmpty() && !selectedAccountFound)' in accounts
assert 'setCurrent(accounts.get(0))' in accounts
assert 'Microsoft Minecraft account' in page and 'supported external authentication server' in page
assert 'The separate social sign-in option is no longer part of FN LAUNCHER.' in page
assert 'beginGoogleSignIn(activity, true)' not in page
assert 'ProfileCosmeticsPage(activity, setupFlow = true' not in page
assert 'claimed != null && setupFlow' in cosmetics
assert 'oauth_pkce_verifier' in backend and 'code_challenge_method=s256' in backend
assert 'grant_type=pkce' in backend and 'auth_code' in backend and 'code_verifier' in backend
callback = backend.split('fun completeBrowserSession(',1)[1].split('suspend fun resendConfirmation',1)[0]
assert 'getQueryParameter("code")' in callback and 'access_token"]' not in callback
assert 'remove("oauth_pkce_verifier")' in callback
print('Aerix home account page and PKCE sign-in wiring passed')
