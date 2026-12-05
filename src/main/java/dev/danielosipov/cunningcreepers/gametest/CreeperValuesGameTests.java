package dev.danielosipov.cunningcreepers.gametest;

import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.CREEPER;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.FLAT;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.creeper;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.CreeperHooks;
import dev.danielosipov.cunningcreepers.CunningCreepers;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * M4: fuse time and explosion radius from config (spec 3.7, PLAN.md), T15, T15b and T15c. Creepers with NBT are
 * created like a chunk load or {@code /summon}: NBT is read before the entity joins the level. No player, so nothing
 * ignites.
 */
@GameTestHolder(CunningCreepers.MODID)
@PrefixGameTestTemplate(false)
public final class CreeperValuesGameTests {
    private CreeperValuesGameTests() {}

    /** A creeper read from {@code nbt}, then added to the level (join event runs after the NBT is applied). */
    private static Creeper load(GameTestHelper h, CompoundTag nbt) {
        Creeper c = EntityType.CREEPER.create(h.getLevel());
        CompoundTag tag = nbt.copy();
        tag.remove("UUID");
        c.load(tag);
        c.setPersistenceRequired();
        Vec3 p = h.absoluteVec(CREEPER);
        c.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(c);
        return c;
    }

    private static CompoundTag nbt(Integer fuse, Integer radius) {
        CompoundTag tag = new CompoundTag();
        if (fuse != null) tag.putShort("Fuse", fuse.shortValue());
        if (radius != null) tag.putByte("ExplosionRadius", radius.byteValue());
        return tag;
    }

    private static void assertValues(GameTestHelper h, String name, Creeper c, int fuse, int radius) {
        if (c.maxSwell != fuse || c.explosionRadius != radius)
            h.fail(name + ": expected fuse " + fuse + " / radius " + radius
                    + ", got " + c.maxSwell + " / " + c.explosionRadius);
    }

    private static void configure(int fuse, int radius) {
        TestConfig.resetAll();
        CcConfig.FUSE_TICKS.set(fuse);
        CcConfig.EXPLOSION_RADIUS.set(radius);
    }

    /**
     * T15: config 20 / 5. A vanilla creeper gets the config values, one with custom NBT keeps them; each value is
     * decided on its own (mixed radius-custom and mixed fuse-custom).
     */
    @GameTest(template = FLAT, batch = "t15", timeoutTicks = 40)
    public static void t15ConfigOnlyReplacesVanillaValues(GameTestHelper h) {
        Creeper vanilla = creeper(h);
        Creeper custom = load(h, nbt(40, 1));
        Creeper customRadius = load(h, nbt(null, 1));
        Creeper customFuse = load(h, nbt(40, null));
        assertValues(h, "vanilla", vanilla, 20, 5);
        assertValues(h, "custom", custom, 40, 1);
        assertValues(h, "customRadius", customRadius, 20, 1);
        assertValues(h, "customFuse", customFuse, 40, 5);
        h.succeed();
    }

    @BeforeBatch(batch = "t15")
    public static void t15Before(ServerLevel level) {
        configure(20, 5);
    }

    @AfterBatch(batch = "t15")
    public static void t15After(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T15b: values set by this mod are flagged and follow later config changes. Config 20 / 5 -> creepers saved ->
     * config back to vanilla -> reloaded creepers revert; unflagged custom values stay across both loads.
     */
    @GameTest(template = FLAT, batch = "t15b", timeoutTicks = 40)
    public static void t15bFlaggedValuesFollowConfig(GameTestHelper h) {
        Creeper vanilla = creeper(h);
        Creeper customRadius = load(h, nbt(null, 1));
        Creeper customFuse = load(h, nbt(40, null));
        assertValues(h, "vanilla, first load", vanilla, 20, 5);
        assertValues(h, "customRadius, first load", customRadius, 20, 1);
        assertValues(h, "customFuse, first load", customFuse, 40, 5);
        CompoundTag savedVanilla = vanilla.saveWithoutId(new CompoundTag());
        CompoundTag savedCustomRadius = customRadius.saveWithoutId(new CompoundTag());
        CompoundTag savedCustomFuse = customFuse.saveWithoutId(new CompoundTag());
        vanilla.discard();
        customRadius.discard();
        customFuse.discard();

        configure(30, 3);
        assertValues(h, "vanilla, reloaded", load(h, savedVanilla), 30, 3);
        assertValues(h, "customRadius, reloaded", load(h, savedCustomRadius), 30, 1);
        assertValues(h, "customFuse, reloaded", load(h, savedCustomFuse), 40, 3);
        h.succeed();
    }

    @BeforeBatch(batch = "t15b")
    public static void t15bBefore(ServerLevel level) {
        configure(20, 5);
    }

    @AfterBatch(batch = "t15b")
    public static void t15bAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T15c: default {@code #cunningcreepers:affected} tag contains creepers and excludes unrelated mobs. */
    @GameTest(template = FLAT, batch = "t15c", timeoutTicks = 40)
    public static void t15cAffectedTagAndNonCreeperSkipped(GameTestHelper h) {
        TestConfig.resetAll();
        if (!EntityType.CREEPER.is(CreeperHooks.AFFECTED)) h.fail("minecraft:creeper is not in #cunningcreepers:affected");
        if (EntityType.ZOMBIE.is(CreeperHooks.AFFECTED)) h.fail("minecraft:zombie is unexpectedly in #cunningcreepers:affected");
        Zombie z = h.spawn(EntityType.ZOMBIE, CREEPER);
        if (!z.isAlive()) h.fail("zombie failed to spawn");
        h.succeed();
    }
}
