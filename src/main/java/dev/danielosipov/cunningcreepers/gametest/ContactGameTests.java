package dev.danielosipov.cunningcreepers.gametest;

import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.CREEPER;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.FLAT;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.assertSwelling;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.at;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.creeper;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.player;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.CunningCreepers;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M2: explosion on contact (spec 3.3), T5–T5e, T12 and T12b. Layout and batch rules: {@link GameTestSupport}. */
@GameTestHolder(CunningCreepers.MODID)
@PrefixGameTestTemplate(false)
public final class ContactGameTests {
    private ContactGameTests() {}

    /**
     * T5: creeper reaches the player before the fuse runs out -> explodes at once, never swings a melee hit. The player
     * starts out of ignition range, so the chase is already running when the fuse starts (vanilla's chase goal only
     * re-checks every 20 ticks).
     */
    @GameTest(template = FLAT, batch = "t05", timeoutTicks = 100)
    public static void t05ExplodesOnContact(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        player(h, 7.5);
        h.onEachTick(() -> {
            if (c.isAlive() && c.swinging) h.fail("creeper swung a melee hit");
        });
        h.succeedWhen(() -> {
            if (c.isAlive()) h.fail("creeper has not exploded yet");
            if (c.getRemovalReason() != Entity.RemovalReason.DISCARDED)
                h.fail("creeper was removed with " + c.getRemovalReason() + ", not by exploding");
            float swell = c.getSwelling(1.0F) * (c.maxSwell - 2);
            if (swell >= c.maxSwell - 0.5F) h.fail("creeper exploded from its fuse (swell " + swell + "), not on contact");
        });
    }

    /**
     * T5b: contact means touching hitboxes. A creeper that cannot move, 0.5 blocks between the hitboxes (inside vanilla
     * melee reach of ~0.83), does not explode on contact even while actively chasing and fusing.
     */
    @GameTest(template = FLAT, batch = "t05b", timeoutTicks = 100)
    public static void t05bNoContactWithGapBetweenHitboxes(GameTestHelper h) {
        Creeper c = creeper(h);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        player(h, CREEPER.x + 0.6 + 0.5);
        h.startSequence()
                .thenWaitUntil(() -> {
                    assertSwelling(h, c);
                    if (!c.isAggressive()) h.fail("chase goal is not active yet");
                })
                .thenExecuteFor(20, () -> {
                    if (!c.isAlive()) h.fail("creeper exploded with a 0.5 block gap between the hitboxes");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t05b")
    public static void t05bBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.FUSE_TICKS.set(100);
    }

    @AfterBatch(batch = "t05b")
    public static void t05bAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T5d: {@code extra_reach=0.6} widens the contact box so a 0.5-block hitbox gap explodes on contact, even when
     * {@code ignite_radius=0} prevents the fuse from ever starting.
     */
    @GameTest(template = FLAT, batch = "t05d", timeoutTicks = 100)
    public static void t05dExtraReachExplodesWithoutFuse(GameTestHelper h) {
        Creeper c = creeper(h);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        player(h, CREEPER.x + 0.6 + 0.5);
        h.onEachTick(() -> {
            if (c.isAlive() && c.getSwellDir() > 0) h.fail("creeper started fusing despite ignite_radius=0");
        });
        h.succeedWhen(() -> {
            if (c.isAlive()) h.fail("creeper did not explode within extra_reach");
            if (c.getRemovalReason() != Entity.RemovalReason.DISCARDED)
                h.fail("creeper was removed with " + c.getRemovalReason() + ", not by exploding");
        });
    }

    @BeforeBatch(batch = "t05d")
    public static void t05dBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.EXTRA_REACH.set(0.6);
        CcConfig.IGNITE_RADIUS.set(0.0);
    }

    @AfterBatch(batch = "t05d")
    public static void t05dAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T05f: an airborne creeper cannot build a ground path, yet must still explode on contact when {@code extra_reach}
     * reaches a survival player outside vanilla melee range (~0.83), even with {@code ignite_radius=0}.
     */
    @GameTest(template = FLAT, batch = "t05f", timeoutTicks = 80)
    public static void t05fAirborneExtraReachExplodesWithoutPath(GameTestHelper h) {
        Creeper c = h.spawn(EntityType.CREEPER, new Vec3(CREEPER.x, 3.0, 8.5));
        c.setNoGravity(true);
        c.setOnGround(false);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        TestPlayers.spawn(h, GameType.SURVIVAL, new Vec3(CREEPER.x + 0.6 + 1.5, 3.0, 8.5));
        h.onEachTick(() -> {
            if (c.isAlive() && c.getSwellDir() > 0) h.fail("creeper started fusing despite ignite_radius=0");
        });
        h.succeedWhen(() -> {
            if (c.isAlive()) h.fail("airborne creeper did not explode within extra_reach");
            if (c.getRemovalReason() != Entity.RemovalReason.DISCARDED)
                h.fail("creeper was removed with " + c.getRemovalReason() + ", not by exploding");
        });
    }

    @BeforeBatch(batch = "t05f")
    public static void t05fBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.EXTRA_REACH.set(2.0);
        CcConfig.IGNITE_RADIUS.set(0.0);
    }

    @AfterBatch(batch = "t05f")
    public static void t05fAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T5e: with {@code contact.enabled=false}, reaching the player does not explode on contact. */
    @GameTest(template = FLAT, batch = "t05e", timeoutTicks = 120)
    public static void t05eContactDisabledDoesNotExplodeOnTouch(GameTestHelper h) {
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 4.5);
        h.startSequence()
                .thenWaitUntil(() -> {
                    if (!c.isAlive()) h.fail("creeper exploded prematurely");
                    if (!c.isAggressive() || c.distanceTo(p) >= 1.0F) h.fail("creeper has not reached player yet");
                })
                .thenExecuteFor(30, () -> {
                    if (!c.isAlive()) h.fail("creeper exploded on contact with contact.enabled=false");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t05e")
    public static void t05eBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.CONTACT.set(false);
        CcConfig.FUSE_TICKS.set(200);
    }

    @AfterBatch(batch = "t05e")
    public static void t05eAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T12: a creative player overlapping the creeper is ignored: no target, no fuse, no contact explosion. */
    @GameTest(template = FLAT, batch = "t12", timeoutTicks = 100)
    public static void t12IgnoresCreativePlayer(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        TestPlayers.spawn(h, GameType.CREATIVE, CREEPER);
        // Checks run in a sequence step: an onEachTick check would also run after the test passed and cleaned up.
        h.startSequence()
                .thenExecuteFor(60, () -> {
                    if (!c.isAlive()) h.fail("creeper exploded next to a creative player");
                    if (c.getTarget() != null) h.fail("creeper targets a creative player");
                    if (c.getSwellDir() > 0) h.fail("creeper fuses next to a creative player");
                })
                .thenSucceed();
    }

    /** T12b: a spectator player overlapping the creeper is ignored: no target, no fuse, no contact explosion. */
    @GameTest(template = FLAT, batch = "t12b", timeoutTicks = 100)
    public static void t12bIgnoresSpectatorPlayer(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        TestPlayers.spawn(h, GameType.SPECTATOR, CREEPER);
        h.startSequence()
                .thenExecuteFor(60, () -> {
                    if (!c.isAlive()) h.fail("creeper exploded next to a spectator player");
                    if (c.getTarget() != null) h.fail("creeper targets a spectator player");
                    if (c.getSwellDir() > 0) h.fail("creeper fuses next to a spectator player");
                })
                .thenSucceed();
    }
}
