package dev.danielosipov.cunningcreepers.logic;

/** Spec 3.7: when a config value replaces a creeper's fuse time or explosion radius on join. */
public final class ConfiguredValue {
    private ConfiguredValue() {}

    /** Applies if the creeper still has the vanilla value, or this mod set the value before (flagged). */
    public static boolean applies(int current, int vanilla, boolean flagged) {
        return flagged || current == vanilla;
    }
}
