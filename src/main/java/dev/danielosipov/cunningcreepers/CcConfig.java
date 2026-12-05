package dev.danielosipov.cunningcreepers;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config ({@code config/cunningcreepers-server.toml}, per-world override in {@code <world>/serverconfig/}).
 * All toggles off and all values at vanilla = vanilla. Toggles marked "on join" decide which goals a creeper gets when
 * it is spawned or loaded; everything else is read live. Labels: {@code assets/cunningcreepers/lang/en_us.json}.
 */
public final class CcConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue RUNNING_FUSE;
    public static final ModConfigSpec.DoubleValue SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue IGNITE_RADIUS;
    public static final ModConfigSpec.DoubleValue DEFUSE_RADIUS;
    public static final ModConfigSpec.BooleanValue CONTACT;
    public static final ModConfigSpec.DoubleValue EXTRA_REACH;
    public static final ModConfigSpec.BooleanValue SEE_THROUGH_TARGETING;
    public static final ModConfigSpec.BooleanValue SEE_THROUGH_IGNITION;
    public static final ModConfigSpec.BooleanValue SEE_THROUGH_TINTED;
    public static final ModConfigSpec.IntValue FUSE_TICKS;
    public static final ModConfigSpec.IntValue EXPLOSION_RADIUS;

    static {
        push("running_fuse");
        RUNNING_FUSE = B
                .comment("Creepers keep moving toward their target while fusing. Applied on join (spawn or chunk load).")
                .translation(key("running_fuse.enabled"))
                .define("enabled", true);
        SPEED_MULTIPLIER = B
                .comment("Movement speed multiplier while fusing (1.0 = normal walking speed).")
                .translation(key("running_fuse.speed_multiplier"))
                .defineInRange("speed_multiplier", 1.0, 0.0, 4.0);
        B.pop();

        push("ignition");
        IGNITE_RADIUS = B
                .comment("Ignition starts when the target is closer than this (vanilla 3).")
                .translation(key("ignition.ignite_radius"))
                .defineInRange("ignite_radius", 3.0, 0.0, 16.0);
        DEFUSE_RADIUS = B
                .comment("Defuses when the target is farther away than this (vanilla 7).")
                .translation(key("ignition.defuse_radius"))
                .defineInRange("defuse_radius", 7.0, 0.0, 32.0);
        B.pop();

        push("contact");
        CONTACT = B
                .comment("Explode instantly on contact (hitboxes touch, widened by extra_reach). Applied on join.")
                .translation(key("contact.enabled"))
                .define("enabled", true);
        EXTRA_REACH = B
                .comment("Extra contact reach in blocks around the creeper hitbox (0 = hitboxes must touch).")
                .translation(key("contact.extra_reach"))
                .defineInRange("extra_reach", 0.0, 0.0, 4.0);
        B.pop();

        push("see_through");
        SEE_THROUGH_TARGETING = B
                .comment("Target players through blocks in #cunningcreepers:see_through. Applied on join.")
                .translation(key("see_through.targeting"))
                .define("targeting", true);
        SEE_THROUGH_IGNITION = B
                .comment("Ignite and stay ignited through blocks in #cunningcreepers:see_through.")
                .translation(key("see_through.ignition"))
                .define("ignition", true);
        SEE_THROUGH_TINTED = B
                .comment("Tinted glass counts as see-through (false by default, giving tinted glass creeper-proof value even though it is in the tag).")
                .translation(key("see_through.tinted_glass"))
                .define("tinted_glass", false);
        B.pop();

        push("creeper");
        FUSE_TICKS = B
                .comment("Fuse time in ticks (vanilla 30). Only applied to creepers with vanilla values or values set by this mod. Applied on join.")
                .translation(key("creeper.fuse_ticks"))
                .defineInRange("fuse_ticks", 30, 1, 600);
        EXPLOSION_RADIUS = B
                .comment("Explosion radius (vanilla 3). Same rule as fuse_ticks. Applied on join.")
                .translation(key("creeper.explosion_radius"))
                .defineInRange("explosion_radius", 3, 0, 32);
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private CcConfig() {}

    private static String key(String path) {
        return CunningCreepers.MODID + ".configuration." + path;
    }

    private static void push(String section) {
        B.translation(key(section)).push(section);
    }
}
