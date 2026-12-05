package dev.danielosipov.cunningcreepers.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Mock players that are real {@link ServerPlayer}s in {@code level.players()}, so creepers target them on their own.
 * Vanilla's {@code makeMockServerPlayerInLevel} is hard-coded creative (creepers ignore it). The player only moves by
 * {@link #moveTo}; it is removed when the test ends (pass or fail), and on failure the test's entities are killed.
 */
public final class TestPlayers {
    private TestPlayers() {}

    public static ServerPlayer spawn(GameTestHelper h, GameType mode, Vec3 relPos) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "cc-mock"), false);
        boolean creative = mode == GameType.CREATIVE;
        boolean spectator = mode == GameType.SPECTATOR;
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public boolean isSpectator() {
                return spectator;
            }

            @Override
            public boolean isCreative() {
                return creative;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(mode);
        moveTo(h, player, relPos);
        h.testInfo.addListener(new Cleanup(h, player));
        return player;
    }

    public static void moveTo(GameTestHelper h, ServerPlayer player, Vec3 relPos) {
        Vec3 abs = h.absoluteVec(relPos);
        player.moveTo(abs.x, abs.y, abs.z, 0.0F, 0.0F);
    }

    private record Cleanup(GameTestHelper h, ServerPlayer player) implements GameTestListener {
        @Override
        public void testStructureLoaded(GameTestInfo testInfo) {}

        @Override
        public void testPassed(GameTestInfo test, GameTestRunner runner) {
            remove();
        }

        @Override
        public void testFailed(GameTestInfo test, GameTestRunner runner) {
            remove();
            h.killAllEntities();
        }

        @Override
        public void testAddedForRerun(GameTestInfo oldTest, GameTestInfo newTest, GameTestRunner runner) {}

        private void remove() {
            if (!player.hasDisconnected()) player.getServer().getPlayerList().remove(player);
        }
    }
}
