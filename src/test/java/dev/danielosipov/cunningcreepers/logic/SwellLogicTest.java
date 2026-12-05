package dev.danielosipov.cunningcreepers.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwellLogicTest {
    private static final double IGNITE = 3.0;
    private static final double DEFUSE = 7.0;

    @Test
    void startsWhenTargetCloserThanIgniteRadius() {
        assertTrue(SwellLogic.shouldRun(-1, true, 2.9 * 2.9, IGNITE));
        assertFalse(SwellLogic.shouldRun(-1, true, 9.0, IGNITE)); // vanilla: strictly below 3
        assertFalse(SwellLogic.shouldRun(-1, false, 0.0, IGNITE));
    }

    @Test
    void keepsRunningWhileSwellingRegardlessOfDistance() {
        assertTrue(SwellLogic.shouldRun(1, true, 100.0, IGNITE));
        assertTrue(SwellLogic.shouldRun(1, false, 0.0, IGNITE));
    }

    @Test
    void igniteRadiusIsConfigurable() {
        assertTrue(SwellLogic.shouldRun(-1, true, 4.9 * 4.9, 5.0));
        assertFalse(SwellLogic.shouldRun(-1, true, 1.0, 0.0));
    }

    @Test
    void swellsWithTargetInRangeAndSight() {
        assertEquals(1, SwellLogic.swellDir(true, 2.0 * 2.0, DEFUSE, () -> true));
        assertEquals(1, SwellLogic.swellDir(true, 49.0, DEFUSE, () -> true)); // vanilla: defuses only above 7
    }

    @Test
    void defusesWithoutTargetBeyondRadiusOrOutOfSight() {
        assertEquals(-1, SwellLogic.swellDir(false, 0.0, DEFUSE, () -> true));
        assertEquals(-1, SwellLogic.swellDir(true, 7.1 * 7.1, DEFUSE, () -> true));
        assertEquals(-1, SwellLogic.swellDir(true, 1.0, DEFUSE, () -> false));
    }

    @Test
    void defuseRadiusIsConfigurable() {
        assertEquals(-1, SwellLogic.swellDir(true, 5.1 * 5.1, 5.0, () -> true));
        assertEquals(1, SwellLogic.swellDir(true, 9.9 * 9.9, 10.0, () -> true));
    }

    @Test
    void skipsSightCheckWithoutTargetOrBeyondDefuseRadius() {
        assertEquals(-1, SwellLogic.swellDir(false, 0.0, DEFUSE, () -> {
            throw new AssertionError("sight should not be checked without a target");
        }));
        assertEquals(-1, SwellLogic.swellDir(true, 7.1 * 7.1, DEFUSE, () -> {
            throw new AssertionError("sight should not be checked beyond defuse radius");
        }));
    }
}
