package dev.danielosipov.cunningcreepers.gametest;

import dev.danielosipov.cunningcreepers.CcConfig;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Config is global server state: tests that change it run in their own batch and reset in {@code @AfterBatch}. */
public final class TestConfig {
    private static final List<ModConfigSpec.ConfigValue<?>> ALL = List.of(
            CcConfig.RUNNING_FUSE, CcConfig.SPEED_MULTIPLIER, CcConfig.IGNITE_RADIUS, CcConfig.DEFUSE_RADIUS,
            CcConfig.CONTACT, CcConfig.EXTRA_REACH, CcConfig.SEE_THROUGH_TARGETING, CcConfig.SEE_THROUGH_IGNITION,
            CcConfig.SEE_THROUGH_TINTED, CcConfig.FUSE_TICKS, CcConfig.EXPLOSION_RADIUS);

    private TestConfig() {}

    public static void resetAll() {
        ALL.forEach(TestConfig::reset);
    }

    private static <T> void reset(ModConfigSpec.ConfigValue<T> value) {
        value.set(value.getDefault());
    }

    /** All toggles off; values stay at their (vanilla) defaults. */
    public static void allTogglesOff() {
        resetAll();
        CcConfig.RUNNING_FUSE.set(false);
        CcConfig.CONTACT.set(false);
        CcConfig.SEE_THROUGH_TARGETING.set(false);
        CcConfig.SEE_THROUGH_IGNITION.set(false);
    }
}
