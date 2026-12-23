package net.kdt.pojavlaunch.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class GameOptionsUtilsTest {
    @Test
    public void missingFullscreenOptionStaysMissing() {
        assertNull(GameOptionsUtils.normalizeFullscreenValue(null));
    }

    @Test
    public void legacyOffValueBecomesCanonicalFalse() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("off"));
    }

    @Test
    public void legacyOnAndNumericValuesAreDisabled() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("on"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("1"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("0"));
    }

    @Test
    public void existingBooleanValuesRemainCanonicalFalse() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("false"));
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue("true"));
    }

    @Test
    public void whitespaceAroundLegacyValuesDoesNotMatter() {
        assertEquals("false", GameOptionsUtils.normalizeFullscreenValue(" off "));
    }
}
