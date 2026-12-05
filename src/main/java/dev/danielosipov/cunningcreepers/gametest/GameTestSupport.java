package dev.danielosipov.cunningcreepers.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Shared layout and assertions. Template "flat" (16x10x16): entities stand at relative y=2 on the line z=8.5, the
 * creeper at x=3.5. Every test has its own batch: a creeper's follow range (16) would reach mock players of
 * neighbouring tests.
 */
final class GameTestSupport {
    static final String FLAT = "flat";
    static final Vec3 CREEPER = at(3.5);

    private GameTestSupport() {}

    static Vec3 at(double x) {
        return new Vec3(x, 2, 8.5);
    }

    static Creeper creeper(GameTestHelper h) {
        return h.spawn(EntityType.CREEPER, CREEPER);
    }

    static ServerPlayer player(GameTestHelper h, double x) {
        return TestPlayers.spawn(h, GameType.SURVIVAL, at(x));
    }

    static void assertSwelling(GameTestHelper h, Creeper c) {
        if (!c.isAlive()) h.fail("creeper is gone");
        if (c.getSwellDir() <= 0) h.fail("creeper is not swelling");
    }

    static void assertDefused(GameTestHelper h, Creeper c) {
        if (!c.isAlive()) h.fail("creeper is gone");
        if (c.getSwellDir() > 0) h.fail("creeper is still swelling");
    }
}
