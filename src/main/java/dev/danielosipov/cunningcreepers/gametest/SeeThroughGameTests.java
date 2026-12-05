package dev.danielosipov.cunningcreepers.gametest;

import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.FLAT;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.assertDefused;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.assertSwelling;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.at;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.creeper;
import static dev.danielosipov.cunningcreepers.gametest.GameTestSupport.player;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.CunningCreepers;
import dev.danielosipov.cunningcreepers.SeeThroughSight;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * M3: seeing through transparent blocks (spec 3.4, 3.5), T5c, T6–T10, T10b, T11b, T13, T14, T14b, T16–T19. Walls span
 * the whole template width (z 0..15) and are 3 blocks high, so the creeper can neither walk around nor jump over them.
 * Layout and batch rules: {@link GameTestSupport}.
 */
@GameTestHolder(CunningCreepers.MODID)
@PrefixGameTestTemplate(false)
public final class SeeThroughGameTests {
    private SeeThroughGameTests() {}

    private static void wall(GameTestHelper h, int x, Block block) {
        for (int y = 2; y <= 4; y++) {
            for (int z = 0; z <= 15; z++) h.setBlock(new BlockPos(x, y, z), block);
        }
    }

    private static void assertTargets(GameTestHelper h, Creeper c, ServerPlayer p) {
        if (c.getTarget() != p) h.fail("creeper does not target the player (target " + c.getTarget() + ")");
    }

    /** Glass wall directly in front of the creeper, player 2 blocks away behind it. */
    private static ServerPlayer behindWall(GameTestHelper h, Block block) {
        wall(h, 4, block);
        return player(h, 5.5);
    }

    private static void assertBlock(GameTestHelper h, Block expected, String why) {
        for (int y = 2; y <= 4; y++) {
            Block actual = h.getBlockState(new BlockPos(4, y, 8)).getBlock();
            if (actual != expected) h.fail(why + ": block at y=" + y + " is " + actual);
        }
    }

    /** T6: player behind glass, 2 blocks -> target acquired, ignites, explosion destroys the glass. */
    @GameTest(template = FLAT, batch = "t06", timeoutTicks = 200)
    public static void t06IgnitesThroughGlassAndBreaksIt(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        ServerPlayer p = behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenWaitUntil(() -> assertTargets(h, c, p))
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenWaitUntil(() -> {
                    if (c.isAlive()) h.fail("creeper has not exploded yet");
                })
                .thenExecute(() -> assertBlock(h, Blocks.AIR, "glass not destroyed"))
                .thenSucceed();
    }

    /**
     * T7: player behind glass, 5 blocks, immobile creeper -> target acquired and kept past vanilla's 60-tick memory
     * (glass counts as sight for forgetting too), no ignition.
     */
    @GameTest(template = FLAT, batch = "t07", timeoutTicks = 200)
    public static void t07TargetsThroughGlassButTooFarToIgnite(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        wall(h, 6, Blocks.GLASS);
        ServerPlayer p = player(h, 8.5);
        h.startSequence()
                .thenWaitUntil(() -> assertTargets(h, c, p))
                .thenExecuteFor(100, () -> {
                    assertTargets(h, c, p);
                    assertDefused(h, c);
                })
                .thenSucceed();
    }

    /** T8: player behind stone, 2 blocks -> no target, no ignition. */
    @GameTest(template = FLAT, batch = "t08", timeoutTicks = 100)
    public static void t08NoTargetBehindStone(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        behindWall(h, Blocks.STONE);
        h.startSequence()
                .thenExecuteFor(60, () -> {
                    assertDefused(h, c);
                    if (c.getTarget() != null) h.fail("creeper targets a player behind stone");
                })
                .thenSucceed();
    }

    /** T9: as T6 with {@code mobGriefing=false} -> explodes, glass stays. */
    @GameTest(template = FLAT, batch = "t09", timeoutTicks = 200)
    public static void t09NoGriefingKeepsGlass(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenWaitUntil(() -> {
                    if (c.isAlive()) h.fail("creeper has not exploded yet");
                })
                .thenExecute(() -> assertBlock(h, Blocks.GLASS, "glass destroyed despite mobGriefing=false"))
                .thenSucceed();
    }

    @BeforeBatch(batch = "t09")
    public static void t09Before(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, level.getServer());
    }

    @AfterBatch(batch = "t09")
    public static void t09After(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, level.getServer());
    }

    /** T10: as T6, then the player steps behind a stone wall -> defuses. */
    @GameTest(template = FLAT, batch = "t10", timeoutTicks = 200)
    public static void t10DefusesWhenHiddenBehindStone(GameTestHelper h) {
        TestConfig.resetAll();
        wall(h, 6, Blocks.STONE);
        Creeper c = creeper(h);
        ServerPlayer p = behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(7.5)))
                .thenWaitUntil(() -> assertDefused(h, c))
                .thenSucceed();
    }

    /**
     * T5c: no contact explosion through glass. Hitboxes 0.2 apart with a glass pane (collision x 4.4375..4.5625) between
     * them, {@code extra_reach=0.5} so they count as touching, ignition off so the fuse cannot end it.
     */
    @GameTest(template = FLAT, batch = "t05c", timeoutTicks = 200)
    public static void t05cNoContactExplosionThroughGlass(GameTestHelper h) {
        wall(h, 4, Blocks.GLASS_PANE);
        Creeper c = h.spawn(EntityType.CREEPER, at(4.1));
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        ServerPlayer p = player(h, 4.9);
        h.startSequence()
                .thenWaitUntil(() -> {
                    assertTargets(h, c, p);
                    if (!c.isAggressive()) h.fail("chase goal is not active yet");
                })
                .thenExecuteFor(40, () -> {
                    if (!c.isAlive()) h.fail("creeper exploded on contact through a glass pane");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t05c")
    public static void t05cBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.EXTRA_REACH.set(0.5);
        CcConfig.SEE_THROUGH_IGNITION.set(false);
    }

    @AfterBatch(batch = "t05c")
    public static void t05cAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T10b: a target seen through glass that steps behind stone is still remembered for a while, then forgotten
     * (vanilla's 60-tick memory). Ignition off, so the creeper stays alive.
     */
    @GameTest(template = FLAT, batch = "t10b", timeoutTicks = 300)
    public static void t10bForgetsTargetBehindStone(GameTestHelper h) {
        wall(h, 6, Blocks.STONE);
        Creeper c = creeper(h);
        ServerPlayer p = behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenWaitUntil(() -> assertTargets(h, c, p))
                .thenExecuteFor(30, () -> assertTargets(h, c, p))
                .thenExecute(() -> TestPlayers.moveTo(h, p, at(7.5)))
                .thenExecuteFor(20, () -> assertTargets(h, c, p))
                .thenWaitUntil(() -> {
                    if (c.getTarget() != null) h.fail("creeper still targets a player hidden behind stone");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t10b")
    public static void t10bBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.SEE_THROUGH_IGNITION.set(false);
    }

    @AfterBatch(batch = "t10b")
    public static void t10bAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T14b: with {@code see_through.tinted_glass=true}, tinted glass becomes see-through -> target acquired. */
    @GameTest(template = FLAT, batch = "t14b", timeoutTicks = 200)
    public static void t14bTintedGlassSeeThroughWhenEnabled(GameTestHelper h) {
        Creeper c = creeper(h);
        ServerPlayer p = behindWall(h, Blocks.TINTED_GLASS);
        h.succeedWhen(() -> assertTargets(h, c, p));
    }

    @BeforeBatch(batch = "t14b")
    public static void t14bBefore(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.SEE_THROUGH_TINTED.set(true);
    }

    @AfterBatch(batch = "t14b")
    public static void t14bAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T16: {@code targeting} off, {@code ignition} on. Ignited in the open, then glass appears between them: the fuse
     * keeps running (extended sight for defusing) and the creeper explodes.
     */
    @GameTest(template = FLAT, batch = "t16", timeoutTicks = 200)
    public static void t16IgnitionAloneKeepsFuseThroughGlass(GameTestHelper h) {
        Creeper c = creeper(h);
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        player(h, 5.5);
        h.startSequence()
                .thenWaitUntil(() -> assertSwelling(h, c))
                .thenExecute(() -> wall(h, 4, Blocks.GLASS))
                .thenWaitUntil(() -> {
                    if (c.isAlive()) h.fail("creeper has not exploded yet");
                })
                .thenExecute(() -> assertBlock(h, Blocks.AIR, "glass not destroyed"))
                .thenSucceed();
    }

    @BeforeBatch(batch = "t16")
    public static void t16Before(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.SEE_THROUGH_TARGETING.set(false);
    }

    @AfterBatch(batch = "t16")
    public static void t16After(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T17: {@code targeting} on, {@code ignition} off. Player behind glass, 2 blocks -> target, but no ignition. */
    @GameTest(template = FLAT, batch = "t17", timeoutTicks = 200)
    public static void t17TargetingAloneDoesNotIgniteThroughGlass(GameTestHelper h) {
        Creeper c = creeper(h);
        ServerPlayer p = behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenWaitUntil(() -> assertTargets(h, c, p))
                .thenExecuteFor(60, () -> assertDefused(h, c))
                .thenSucceed();
    }

    @BeforeBatch(batch = "t17")
    public static void t17Before(ServerLevel level) {
        TestConfig.resetAll();
        CcConfig.SEE_THROUGH_IGNITION.set(false);
    }

    @AfterBatch(batch = "t17")
    public static void t17After(ServerLevel level) {
        TestConfig.resetAll();
    }

    /**
     * T18: chasing a target hidden behind stone stays vanilla. Vanilla only re-paths to a target it can see, so the
     * creeper keeps walking to where the player was; it must not track the player's new position.
     */
    @GameTest(template = FLAT, batch = "t18", timeoutTicks = 200)
    public static void t18ChaseBehindStoneStaysVanilla(GameTestHelper h) {
        TestConfig.resetAll();
        for (int y = 2; y <= 4; y++) {
            for (int z = 0; z <= 6; z++) h.setBlock(new BlockPos(10, y, z), Blocks.STONE);
        }
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 12.5);
        BlockPos[] pathedTo = new BlockPos[1];
        h.startSequence()
                .thenWaitUntil(() -> {
                    assertTargets(h, c, p);
                    if (!c.isAggressive() || c.getNavigation().isDone()) h.fail("creeper is not chasing yet");
                })
                .thenExecute(() -> {
                    pathedTo[0] = c.getNavigation().getPath().getTarget();
                    TestPlayers.moveTo(h, p, new Vec3(12.5, 2, 2.5));
                })
                .thenExecuteFor(15, () -> {
                    Path path = c.getNavigation().getPath();
                    if (path != null && !path.getTarget().equals(pathedTo[0]))
                        h.fail("creeper re-pathed to a player it cannot see: " + path.getTarget() + " was " + pathedTo[0]);
                })
                .thenSucceed();
    }

    /**
     * T19: a target behind glass that moves along the glass is followed (extended sight re-paths the chase). The
     * player stays more than 3 blocks from the reachable side, so the creeper does not ignite.
     */
    @GameTest(template = FLAT, batch = "t19", timeoutTicks = 300)
    public static void t19FollowsTargetAlongGlass(GameTestHelper h) {
        TestConfig.resetAll();
        wall(h, 8, Blocks.GLASS);
        Creeper c = creeper(h);
        ServerPlayer p = player(h, 11.5);
        h.startSequence()
                .thenWaitUntil(() -> {
                    assertTargets(h, c, p);
                    if (h.relativeVec(c.position()).x < 7.0) h.fail("creeper has not reached the glass");
                })
                .thenExecute(() -> TestPlayers.moveTo(h, p, new Vec3(11.5, 2, 2.5)))
                .thenWaitUntil(() -> {
                    double z = h.relativeVec(c.position()).z;
                    if (z > 4.5) h.fail("creeper did not follow along the glass (z " + z + ")");
                })
                .thenSucceed();
    }

    /** T11b: all toggles off -> no target and no ignition behind glass (vanilla; T11 covers the running fuse). */
    @GameTest(template = FLAT, batch = "t11b", timeoutTicks = 100)
    public static void t11bAllTogglesOffNoTargetBehindGlass(GameTestHelper h) {
        Creeper c = creeper(h);
        behindWall(h, Blocks.GLASS);
        h.startSequence()
                .thenExecuteFor(60, () -> {
                    assertDefused(h, c);
                    if (c.getTarget() != null) h.fail("creeper targets a player behind glass with all toggles off");
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = "t11b")
    public static void t11bBefore(ServerLevel level) {
        TestConfig.allTogglesOff();
    }

    @AfterBatch(batch = "t11b")
    public static void t11bAfter(ServerLevel level) {
        TestConfig.resetAll();
    }

    /** T13: the extended-sight ray passes tagged blocks (glass, tinted glass, leaves, ice), not stone or barrier. */
    @GameTest(template = FLAT, batch = "t13")
    public static void t13SeeThroughSightRespectsTag(GameTestHelper h) {
        TestConfig.resetAll();
        Block[] passes = {Blocks.GLASS, Blocks.GLASS_PANE, Blocks.RED_STAINED_GLASS, Blocks.RED_STAINED_GLASS_PANE,
                Blocks.TINTED_GLASS, Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.ICE, Blocks.IRON_BARS,
                Blocks.SLIME_BLOCK, Blocks.HONEY_BLOCK};
        Block[] blocks = {Blocks.STONE, Blocks.BARRIER};
        for (Block b : passes) {
            if (!rayAcross(h, b, true)) h.fail(b + " blocks the extended-sight ray");
        }
        for (Block b : blocks) {
            if (rayAcross(h, b, true)) h.fail(b + " does not block the extended-sight ray");
        }
        if (rayAcross(h, Blocks.TINTED_GLASS, false)) h.fail("tinted glass passes with tinted_glass=false");
        if (!rayAcross(h, Blocks.GLASS, false)) h.fail("glass blocks the ray with tinted_glass=false");
        h.succeed();
    }

    /**
     * Ray from x=1.5 to x=6.5 at eye height through a single block at x=4. Fails the test if the block does not block
     * the vanilla ray: otherwise "passes" would prove nothing.
     */
    private static boolean rayAcross(GameTestHelper h, Block block, boolean tintedSeeThrough) {
        BlockPos pos = new BlockPos(4, 3, 8);
        h.setBlock(pos, block);
        Vec3 from = h.absoluteVec(new Vec3(1.5, 3.5, 8.5));
        Vec3 to = h.absoluteVec(new Vec3(6.5, 3.5, 8.5));
        HitResult vanilla = h.getLevel().clip(
                new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (vanilla.getType() != HitResult.Type.BLOCK) h.fail(block + " does not block the vanilla ray");
        boolean clear = SeeThroughSight.clearRay(h.getLevel(), from, to, tintedSeeThrough);
        h.setBlock(pos, Blocks.AIR);
        return clear;
    }

    /** T14: tinted glass blocks targeting and ignition by default ({@code see_through.tinted_glass=false}). */
    @GameTest(template = FLAT, batch = "t14", timeoutTicks = 100)
    public static void t14TintedGlassBlockedByDefault(GameTestHelper h) {
        TestConfig.resetAll();
        Creeper c = creeper(h);
        behindWall(h, Blocks.TINTED_GLASS);
        h.startSequence()
                .thenExecuteFor(60, () -> {
                    assertDefused(h, c);
                    if (c.getTarget() != null) h.fail("creeper targets a player behind tinted glass by default");
                })
                .thenSucceed();
    }
}
