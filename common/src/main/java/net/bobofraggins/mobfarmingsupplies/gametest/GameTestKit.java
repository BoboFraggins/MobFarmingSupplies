package net.bobofraggins.mobfarmingsupplies.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.bobofraggins.mobfarmingsupplies.MobFarmingSuppliesCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Shared pieces for the mod's game tests. Every test runs on {@link #PLATFORM}: a 15x8x15 space
 * with a smooth stone floor (made by {@code tools/make_gametest_platform.py}). In a test's own
 * coordinates the floor is y={@link #FLOOR_Y} and blocks go one above it.
 *
 * <p>The tests live in common and are handed to each loader as a list of {@link Spec}s
 * ({@link MFSGameTests#all()}), registered through {@link MFSTestInstance#registerAll}.
 * They are development only: the release jars leave this package out.
 */
public final class GameTestKit {

    public static final String MODID = MobFarmingSuppliesCommon.MODID;
    public static final Identifier PLATFORM = Identifier.fromNamespaceAndPath(MODID, "gametest/platform");

    /** The floor's height in a test's own coordinates. */
    public static final int FLOOR_Y = 0;
    /** Middle of the platform, one above the floor. */
    public static final BlockPos CENTRE = new BlockPos(7, FLOOR_Y + 1, 7);

    private GameTestKit() {}

    /** One game test: its id ({@code mobfarmingsupplies:<batch>/<name>}), time limit and body. */
    public record Spec(Identifier id, int maxTicks, Consumer<GameTestHelper> body) {}

    public static Spec test(String batch, String name, int maxTicks, Consumer<GameTestHelper> body) {
        return new Spec(Identifier.fromNamespaceAndPath(MODID, batch + "/" + name), maxTicks, body);
    }

    /**
     * A stand-in player two blocks north of {@link #CENTRE}, facing it (south). It isn't in the
     * server's player list: vanilla's mock player is, so it gets the mod's join packets, which
     * NeoForge refuses to send over a connection that never agreed on the mod's channels. Its
     * connection drops whatever is sent to it, so opening screens works. It plays in survival.
     */
    public static ServerPlayer player(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "mfs-test-player");
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, ChannelFutureListener listener) {}
        };
        // The game test server's default is creative, where buckets and bottles aren't used up.
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(CENTRE.north(2)));
        player.snapTo(at.x, at.y, at.z, 0f, 30f);
        // Placed blocks face by where the head looks, which snapTo leaves wherever the constructor put it.
        player.setYHeadRot(0f);
        player.setYBodyRot(0f);
        return player;
    }

    /** Ends a {@link #player}: closes whatever it has open. */
    public static void remove(GameTestHelper helper, ServerPlayer player) {
        player.closeContainer();
    }

    public static boolean isOurs(Identifier id) {
        return id.getNamespace().equals(MODID);
    }

    /** Collects every problem in a test before failing, so one run shows them all. */
    public static final class Problems {
        private final List<String> list = new ArrayList<>();

        public void add(String problem) {
            list.add(problem);
        }

        public boolean isEmpty() {
            return list.isEmpty();
        }

        /** Fails {@code helper} with every problem, or succeeds. */
        public void finish(GameTestHelper helper) {
            if (list.isEmpty()) {
                helper.succeed();
            } else {
                helper.fail(list.size() + " problem(s):\n  - " + String.join("\n  - ", list));
            }
        }
    }
}
