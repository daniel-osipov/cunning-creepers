package dev.danielosipov.cunningcreepers.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConfiguredValueTest {
    private static final int VANILLA_FUSE = 30;

    @Test
    void appliesToVanillaValue() {
        assertTrue(ConfiguredValue.applies(30, VANILLA_FUSE, false));
    }

    @Test
    void keepsCustomValueWithoutFlag() {
        assertFalse(ConfiguredValue.applies(40, VANILLA_FUSE, false));
        assertFalse(ConfiguredValue.applies(20, VANILLA_FUSE, false));
    }

    @Test
    void appliesToValueSetByThisModEarlier() {
        // Config changed since the last load (e.g. 20 -> 25, or back to vanilla).
        assertTrue(ConfiguredValue.applies(20, VANILLA_FUSE, true));
        assertTrue(ConfiguredValue.applies(30, VANILLA_FUSE, true));
    }
}
