#!/usr/bin/env python3
"""Verify launch voice is carried to GameActivity and starts only after its window resumes."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
main = root / "app_pojavlauncher/src/main"
java = main / "java/net/kdt/pojavlaunch"

bridge = (java / "aerix/bridge/PojavLaunchBridge.kt").read_text()
handoff = (java / "lifecycle/ContextAwareDoneListener.java").read_text()
game = (java / "game/GameActivity.java").read_text()
player = (java / "aerix/bridge/LaunchVoicePlayer.kt").read_text()
fast_client = (java / "aerix/ui/screens/FastClientScreen.kt").read_text()

assert "fun consumePendingLaunchVoice(): String" in bridge
assert "pendingLaunchVoice = LaunchVoicePlayer.Track.JAVA" in bridge
assert "voiceTrack: LaunchVoicePlayer.Track? = null" in bridge
assert "voiceTrack ?: if (instance.fastClientVersion != null)" in bridge
assert "LaunchVoicePlayer.Track.FAST_CLIENT" in bridge
assert "LaunchVoicePlayer.play(" not in bridge, "audio must not start in the launcher process"
assert "GameActivity.INTENT_LAUNCH_VOICE" in handoff
assert "PojavLaunchBridge.consumePendingLaunchVoice()" in handoff
assert 'INTENT_LAUNCH_VOICE = "intent_launch_voice"' in game
assert "private boolean mLaunchVoiceStarted;" in game
resume = game.split("protected void onPostResume()", 1)[1].split("private void acknowledgeLaunchWhenReady()", 1)[0]
assert "hideLoadingScreen()" in resume
assert "mLaunchVoiceStarted = true" in resume
assert "LaunchVoicePlayer.INSTANCE.play(getApplicationContext(), voiceTrack)" in resume
assert resume.index("hideLoadingScreen()") < resume.index("LaunchVoicePlayer.INSTANCE.play")
assert "Track.FAST_CLIENT" in player and "Track.JAVA" in player
assert "R.raw.fn_java_launch_voice" in player
assert "R.raw.fn_fast_client_launch_voice" in player
assert (main / "res/raw/fn_java_launch_voice.mp4").is_file()
assert (main / "res/raw/fn_fast_client_launch_voice.mp4").is_file()
assert "voiceTrack = LaunchVoicePlayer.Track.FAST_CLIENT" in fast_client

print("FN launch voice is transferred to the game process and starts after its window resumes")
