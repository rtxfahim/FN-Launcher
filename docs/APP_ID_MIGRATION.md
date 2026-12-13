# FN LAUNCHER 1.0.0 — Android package and data folder

The first FN LAUNCHER release uses this Android application ID:

```
file.fnlaunchr.top
```

The debug/testing build is a separate package:

```
file.fnlaunchr.top.debug
```

Android uses the application ID for the app-private data directory. On a typical Android installation, the release app's private directory is:

```
/data/user/0/file.fnlaunchr.top
```

The external app-specific directory also includes `file.fnlaunchr.top` under Android's `Android/data` tree. The internal source namespace `net.kdt.pojavlaunch` remains for existing Java/Kotlin modules and does not control the installed package or data directory.

## Existing installations

FN LAUNCHER 1.0.0 is a new package. Android treats it as a separate app from prior installs using `net.al.aerixlauncher`, `net.al.aerixlauncher.debug`, or `net.kdt.pojavlaunch`. It will not update those package IDs in place and will not automatically move their private data.

Keep the old app installed until the new one has launched successfully and you have checked your game files. On Android versions with the supported data import flow, use the first-run import prompt or the launcher's Settings → Import data action to copy accessible game files, instances and control maps from the previous launcher.

Android keeps private app data isolated by package ID. Saved account tokens, preferences, caches and installed Java runtimes do not automatically transfer. Sign in again and install the required Java runtimes in FN LAUNCHER 1.0.0. Do not delete the previous app until your worlds and instances are confirmed in the new one.
