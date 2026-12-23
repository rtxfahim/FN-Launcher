package net.kdt.pojavlaunch.utils;

import android.util.Log;

public class GameOptionsUtils {
    /**
     * Parse an integer. If the input value is null or not a valid integer, return the default value.
     * @param value the String to parse
     * @param defaultValue the default value
     * @return the parsed value or default
     */
    public static int parseIntDefault(String value, int defaultValue) {
        if(value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        }catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Decrease cloud rendering distance in order to avoid the Mali cloud rendering slowdown bug
     */
    private static void fixDeathCloud() {
        GpuUtils.GLInfo info = GpuUtils.getGlInfo();
        if(!info.isArm()) return; // Not an affected GPU
        int cloudRange = parseIntDefault(MCOptionUtils.get("cloudRange"), 128);
        if(cloudRange <= 64) return; // Not affected below 117 (but let's err on the safe side)
        MCOptionUtils.set("cloudRange", "64");
    }

    /**
     * Disable the Narrator. Clicking on the button, even though it says "Not Supported", turns it
     * on and causes MC to generate insanely large log files when starting again
     */
    private static void disableNarrator() {
        if(parseIntDefault(MCOptionUtils.get("narrator"), 0) == 0) return;
        MCOptionUtils.set("narrator", "0");
    }

    /**
     * The launcher already presents Minecraft in immersive fullscreen, so Minecraft's own
     * fullscreen option must be a canonical boolean false. Older profiles and client presets may
     * contain aliases such as "off", "on", "0" or "1"; Minecraft 1.21+ rejects those strings
     * instead of parsing them as booleans.
     *
     * @param value raw value read from options.txt
     * @return null when the option is absent, otherwise the canonical disabled value
     */
    static String normalizeFullscreenValue(String value) {
        return value == null ? null : "false";
    }

    /**
     * Disable fullscreen. Normalize every present value, not only the two values this launcher
     * used to write, so legacy "off"/"on" values cannot leak into Minecraft's strict parser.
     */
    private static void disableFullscreen() {
        String fullscreen = MCOptionUtils.get("fullscreen");
        String normalized = normalizeFullscreenValue(fullscreen);
        if (normalized != null && !normalized.equals(fullscreen)) {
            MCOptionUtils.set("fullscreen", normalized);
        }
    }

    public static void fixOptions(boolean isLtw) {
        try {
            MCOptionUtils.load();
        }catch (Exception e) {
            Log.e("Tools", "Failed to load config", e);
        }

        if(isLtw) fixDeathCloud();
        disableFullscreen();
        disableNarrator();

        try {
            MCOptionUtils.save();
        }catch (Exception e) {
            Log.e("Tools", "Failed to save config", e);
        }
    }
}
