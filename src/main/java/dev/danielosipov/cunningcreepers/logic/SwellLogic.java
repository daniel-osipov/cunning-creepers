package dev.danielosipov.cunningcreepers.logic;

import java.util.function.BooleanSupplier;

/** Vanilla {@code SwellGoal} decisions with configurable radii. Sight is passed in (vanilla or extended). */
public final class SwellLogic {
    private SwellLogic() {}

    /** {@code SwellGoal#canUse}: already swelling, or a target closer than the ignite radius. */
    public static boolean shouldRun(int swellDir, boolean hasTarget, double distSqr, double igniteRadius) {
        return swellDir > 0 || hasTarget && distSqr < igniteRadius * igniteRadius;
    }

    /** {@code SwellGoal#tick}: +1 (swell) with a seen target within the defuse radius, else -1 (defuse). */
    public static int swellDir(boolean hasTarget, double distSqr, double defuseRadius, BooleanSupplier inSight) {
        return hasTarget && distSqr <= defuseRadius * defuseRadius && inSight.getAsBoolean() ? 1 : -1;
    }
}
