package net.kdt.pojavlaunch.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class GameOptionsUtilsTest {
    @Test public void missingOptionStaysMissing() {
        assertNull(GameOptionsUtils.normalizeFullscreenValue(null));
    }
    @Test public void legacyOffBecomesFalse() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("off"));
    }
    @Test public void legacyAliasesBecomeFalse() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("on"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("0"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("1"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("true"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("false"));
    }
}
