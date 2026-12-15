/*
 * FN Launcher first-run interactive guide.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package net.kdt.pojavlaunch.aerix.guide

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.kdt.pojavlaunch.aerix.bridge.AerixPreferences

/**
 * The guide advances only when the user activates the exact control highlighted by the current
 * step. The installation step remains active until the actual game profile has been created.
 */
object AerixGuideState {
    const val HOME_SETTINGS = "home_settings"
    const val ABOUT_TAB = "about_tab"
    const val UPDATES_CHECK = "updates_check"
    const val CREATE_INSTANCE = "create_instance"
    const val MINECRAFT_VERSION = "minecraft_version"
    const val LOADER = "loader"
    const val INSTALL_VERSION = "install_version"
    const val HOME_RETURN = "home_return"

    // Retained aliases for existing launcher components that still publish their legacy anchors.
    const val CREATE = CREATE_INSTANCE
    const val SETTINGS = HOME_SETTINGS
    const val LIBRARY = "library"
    const val PLAY = "play"
    const val MODPACKS = "modpacks"

    var runId by mutableIntStateOf(0)
        private set

    private val targetOrder = listOf(
        HOME_SETTINGS,
        ABOUT_TAB,
        UPDATES_CHECK,
        CREATE_INSTANCE,
        MINECRAFT_VERSION,
        LOADER,
        INSTALL_VERSION,
        HOME_RETURN
    )

    var running by mutableStateOf(false)
        private set
    var stepIndex by mutableIntStateOf(0)
        private set
    var showSuccess by mutableStateOf(false)
        private set
    private var installPending by mutableStateOf(false)

    val currentTarget: String?
        get() = if (running) targetOrder.getOrNull(stepIndex) else null

    /** Starts after the user explicitly chooses Start Tutorial. */
    fun start() {
        runId++
        stepIndex = 0
        installPending = false
        showSuccess = false
        running = true
        AerixPreferences.saveGuideV107ChoiceSaved(true)
        AerixPreferences.saveGuidePlayed(true)
    }

    /** Compatibility for older entry points; new installs use the explicit Start/Skip dialog. */
    fun startOnFirstRun() = start()

    fun replay() = start()

    /** Skip is a persisted choice; the offer is not shown again on this installation. */
    fun skip() {
        running = false
        installPending = false
        showSuccess = false
        AerixPreferences.saveGuideV107ChoiceSaved(true)
        AerixPreferences.saveGuidePlayed(true)
    }

    /**
     * Called by a real UI control after it has received the tap. The install action is special:
     * it cannot move forward until the installer reports a successful profile creation.
     */
    fun onTargetTapped(key: String): Boolean {
        if (!running || currentTarget != key) return false
        if (key == INSTALL_VERSION) {
            installPending = true
            return true
        }
        if (key == HOME_RETURN) {
            finish()
            return true
        }
        stepIndex = (stepIndex + 1).coerceAtMost(targetOrder.lastIndex)
        return true
    }

    fun installCompleted() {
        if (!running || currentTarget != INSTALL_VERSION || !installPending) return
        installPending = false
        stepIndex = targetOrder.indexOf(HOME_RETURN)
    }

    fun installFailed() {
        if (currentTarget == INSTALL_VERSION) installPending = false
    }

    fun finish() {
        running = false
        installPending = false
        AerixPreferences.saveGuideV107ChoiceSaved(true)
        AerixPreferences.saveGuidePlayed(true)
        showSuccess = true
    }

    fun dismissSuccess() {
        showSuccess = false
    }
}

/** Eight beginner actions, each anchored to the real control the player must tap. */
fun rememberGuideSteps(): List<GuideStep> = listOf(
    GuideStep(
        key = AerixGuideState.HOME_SETTINGS,
        anchor = AerixGuideState.HOME_SETTINGS,
        title = "Open Settings",
        body = "Tap Settings on the Home screen to open the launcher's configuration."
    ),
    GuideStep(
        key = AerixGuideState.ABOUT_TAB,
        anchor = AerixGuideState.ABOUT_TAB,
        title = "Find About",
        body = "Open the About tab. This page contains launcher information and the update checker."
    ),
    GuideStep(
        key = AerixGuideState.UPDATES_CHECK,
        anchor = AerixGuideState.UPDATES_CHECK,
        title = "Check for Updates",
        body = "Tap Check Updates to look for a newer FN Launcher version. Close the update window to continue."
    ),
    GuideStep(
        key = AerixGuideState.CREATE_INSTANCE,
        anchor = AerixGuideState.CREATE_INSTANCE,
        title = "Install a Minecraft Version",
        body = "Open Create Instance from the navigation rail. This is where game versions are installed."
    ),
    GuideStep(
        key = AerixGuideState.MINECRAFT_VERSION,
        anchor = AerixGuideState.MINECRAFT_VERSION,
        title = "Choose Minecraft Version",
        body = "Tap one of the Minecraft versions in the list to select the game version you want."
    ),
    GuideStep(
        key = AerixGuideState.LOADER,
        anchor = AerixGuideState.LOADER,
        title = "Choose a Mod Loader",
        body = "Select Vanilla, Fabric, Forge or another available loader for your chosen Minecraft version."
    ),
    GuideStep(
        key = AerixGuideState.INSTALL_VERSION,
        anchor = AerixGuideState.INSTALL_VERSION,
        title = "Install Your Version",
        body = "Tap Install to create the selected Minecraft profile. The guide continues after installation succeeds."
    ),
    GuideStep(
        key = AerixGuideState.HOME_RETURN,
        anchor = AerixGuideState.HOME_RETURN,
        title = "Return to Home",
        body = "Tap the FN Home icon in the navigation rail. Your basic setup guide will then be complete."
    )
)
