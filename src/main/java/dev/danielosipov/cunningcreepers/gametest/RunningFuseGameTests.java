package dev.danielosipov.cunningcreepers.gametest;

import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.FLAT;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.assertDefused;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.assertSwelling;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.at;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.creeper;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.player;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.CunningCreepers;
import dev.danielosipov.cunningcreepers.goal.RunningSwellGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * M1: moving while fusing (spec 3.2), T1–T4, T11 and T20–T22. Layout and batch rules: {@link GameTestSupport}.
 */
@GameTestHolder(CunningCreepers.MODID)
@PrefixGameTestTemplate(false)
public final class RunningFuseGameTests {
    private RunningFuseGameTests() {}

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        return Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z));
    }

    /** T1: player 2 blocks away with clear sight -> ignites (vanilla parity). */
    @GameTest(template = FLAT, batch = "t01", timeoutTicks = 100)
    public static void t01IgnitesWithClearSight(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        player(h, 5.5);
        h.succeedWhen(() -> assertSwelling(h, c));
    }

    /** T2: while fusing, the creeper keeps moving toward its target. */
    @GameTest(template = FLAT, batch = "t02", timeoutTicks = 100)
    public static void t02MovesWhileFusing(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        player(h, 6.0);
        Vec3[] ignitedAt = new Vec3[1];
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenIdle(2)
                .thenExecute(() -> ignitedAt[0] = c.position())
                .thenWaitUntil(() -> {
                    assertSwelling(h, c);
                    double moved = c.position().x - ignitedAt[0].x;
                    if (moved < 0.5) h.fail("creeper moved only " + moved + " toward target while fusing");
                })
                .thenSucceed();
    }

    /** T3: player moves beyond 7 blocks -> defuses. */
    @GameTest(template = FLAT, batch = "t03", timeoutTicks = 100)
    public static void t03DefusesBeyondDefuseRadius(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 5.5);
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(14.5)))
                .thenWaitUntil(() -> assertDefused(h, c))
                .thenSucceed();
    }

    /** T4: player steps behind a stone wall -> defuses. */
    @GameTest(template = FLAT, batch = "t04", timeoutTicks = 100)
    public static void t04DefusesBehindStoneWall(GameTestHelper h) {
        TestConfig.resetAll();
        for (int y = 2; y <= 4; y++) {
            for (int z = 5; z <= 12; z++) h.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        }
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 5.5);
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(7.5)))
                .thenWaitUntil(() -> assertDefused(h, c))
                .thenSucceed();
    }

    /** T11: all toggles off -> creeper stands still while fusing (vanilla). */
    @GameTest(template = FLAT, batch = "t11", timeoutTicks = 100)
    public static void t11AllTogglesOffIsVanilla(GameTestHelper h) {
        Creeper c = creeper(h);
        player(h, 6.0);
        Vec3[] ignitedAt = new Vec3[1];
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenIdle(2)
                .thenExecute(() -> ignitedAt[0] = c.position())
                .thenIdle(15)
                .thenExecute(() -> {
                    assertSwelling(h, c);
                    double moved = horizontalDistance(c.position(), ignitedAt[0]);
                    if (moved > 0.15) h.fail("creeper moved " + moved + " while fusing with running_fuse off");
                })
                .thenSucceed();
    }

    /**
     * T20: {@code speed_multiplier=2} doubles the movement speed while fusing and is removed on defuse. The modifier is
     * set once, not replaced every tick (each replacement marks the attribute dirty and syncs it to clients). Contact
     * off and a long fuse, so the creeper survives the chase.
     */
    @GameTest(template = FLAT, batch = "t20", timeoutTicks = 200)
    public static void t20SpeedMultiplierWhileFusing(GameTestHelper h) {
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 5.5);
        AttributeInstance speed = c.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier[] first = new AttributeModifier[1];
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> {
                    first[0] = speed.getModifier(RunningSwellGoal.SPEED_ID);
                    if (first[0] == null) h.fail("no speed modifier while fusing");
                    if (Math.abs(speed.getValue() - 2.0 * speed.getBaseValue()) > 1e-9)
                        h.fail("speed " + speed.getValue() + " is not twice the base " + speed.getBaseValue());
                })
                .thenExecuteFor(5, () -> {
                    assertSwelling(h, c);
                    if (speed.getModifier(RunningSwellGoal.SPEED_ID) != first[0])
                        h.fail("speed modifier was replaced while fusing");
                })
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(15.5)))
                .thenWaitUntil(() -> assertDefused(h, c))
                .thenExecute(() -> {
                    if (speed.hasModifier(RunningSwellGoal.SPEED_ID)) h.fail("speed modifier kept after defusing");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t20")
    public static void t20Before(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.SPEED_MULTIPLIER.set(2.0);
        CcConfig.CONTACT.set(false);
        CcConfig.FUSE_TICKS.set(200);
    }

    @AfterBatch(batch = "t20")
    public static void t20After(ServerLevel level) {
        TestConfig.resetAll();
    }

    @BeforeBatch(batch = "t11")
    public static void t11Before(ServerLevel level) {
        TestConfig.allTogglesOff();
    }

    @AfterBatch(batch = "t11")
    public static void t11After(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T21: custom {@code ignite_radius} and {@code defuse_radius} override vanilla 3 and 7 live. */
    @GameTest(template = FLAT, batch = "t21", timeoutTicks = 120)
    public static void t21CustomIgniteAndDefuseRadii(GameTestHelper h) {
        Creeper c = creeper(h);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        ServerPlayer p = player(h, 7.5);
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(9.5)))
                .thenWaitUntil(() -> assertDefused(h, c))
                .thenSucceed();
    }

    @BeforeBatch(batch = "t21")
    public static void t21Before(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.IGNITE_RADIUS.set(5.0);
        CcConfig.DEFUSE_RADIUS.set(5.5);
        CcConfig.FUSE_TICKS.set(200);
        CcConfig.CONTACT.set(false);
    }

    @AfterBatch(batch = "t21")
    public static void t21After(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T22: vanilla flint-and-steel ignition ({@code ignite()}) still explodes without a target. */
    @GameTest(template = FLAT, batch = "t22", timeoutTicks = 80)
    public static void t22FlintAndSteelIgniteStillExplodes(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        c.ignite();
        h.succeedWhen(() -> {
            if (c.isAlive()) h.fail("ignited creeper has not exploded yet");
            if (c.getRemovalReason() != Entity.RemovalReason.DISCARDED)
                h.fail("unexpected removal " + c.getRemovalReason());
        });
    }
}
