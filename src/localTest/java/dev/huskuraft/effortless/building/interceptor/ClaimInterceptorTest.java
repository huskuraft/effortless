package dev.huskuraft.effortless.building.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nonnull;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.ResourceKey;
import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.platform.Plugin;
import dev.huskuraft.universal.api.platform.Server;
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbChunkClaimsManager;
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbChunksPlugin;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacChunkClaimsManager;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacClientPlugin;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacPlugin;

// the bridges are checked by checkPluginApis; this covers the decisions on top
class ClaimInterceptorTest {

    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID TEAMMATE = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static final BlockPosition CLAIMED = new BlockPosition(-17, 64, 40);
    private static final BlockPosition WILD = new BlockPosition(100, 64, 100);

    private static final ResourceLocation OVERWORLD = Fakes.of(ResourceLocation.class, Map.of("getNamespace", "minecraft", "getPath", "overworld"));
    @SuppressWarnings("unchecked")
    private static final World WORLD = Fakes.of(World.class, Map.of("getDimensionId", Fakes.of(ResourceKey.class, Map.of("location", OVERWORLD))));

    private static Player player(UUID id) {
        return Fakes.of(Player.class, Map.of("getId", id));
    }

    // protects CLAIMED from everyone but OWNER and TEAMMATE, as FTB Chunks would for a team and its allies
    private static final class FtbProtection implements FtbChunksInterceptor.Protection {

        final List<Object[]> questions = new ArrayList<>();

        @Override
        public boolean isBlockProtected(Player player, BlockPosition blockPosition) {
            questions.add(new Object[]{player, blockPosition});
            return blockPosition.equals(CLAIMED) && !Set.of(OWNER, TEAMMATE).contains(player.getId());
        }
    }

    @Test
    void ftbChunksLetsThroughWhomItAllows() {
        var interceptor = new FtbChunksInterceptor(new FtbProtection());
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(OWNER), WORLD, CLAIMED));
        assertTrue(interceptor.allowInteraction(player(TEAMMATE), WORLD, CLAIMED));
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, WILD));
    }

    @Test
    void ftbChunksStopsWhomItProtectsAgainst() {
        assertFalse(new FtbChunksInterceptor(new FtbProtection()).allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    @Test
    void ftbChunksAsksAboutTheExactPlayerAndBlock() {
        var protection = new FtbProtection();
        var stranger = player(STRANGER);
        new FtbChunksInterceptor(protection).allowInteraction(stranger, WORLD, CLAIMED);
        assertEquals(1, protection.questions.size());
        assertSame(stranger, protection.questions.get(0)[0]);
        assertEquals(CLAIMED, protection.questions.get(0)[1]);
    }

    // protects CLAIMED from everyone but OWNER and TEAMMATE, as a claim with a party would
    private static final class OpenPacProtection implements OpenPacInterceptor.Protection {

        final List<Object[]> questions = new ArrayList<>();

        @Override
        public boolean isBlockProtected(Player player, World world, BlockPosition blockPosition) {
            questions.add(new Object[]{player, world, blockPosition});
            return blockPosition.equals(CLAIMED) && !Set.of(OWNER, TEAMMATE).contains(player.getId());
        }
    }

    @Test
    void openPacLetsThroughWhomItAllows() {
        var interceptor = new OpenPacInterceptor(new OpenPacProtection());
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(OWNER), WORLD, CLAIMED));
        assertTrue(interceptor.allowInteraction(player(TEAMMATE), WORLD, CLAIMED));
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, WILD));
    }

    @Test
    void openPacStopsWhomItProtectsAgainst() {
        assertFalse(new OpenPacInterceptor(new OpenPacProtection()).allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    @Test
    void openPacAsksAboutTheExactPlayerWorldAndBlock() {
        var protection = new OpenPacProtection();
        var stranger = player(STRANGER);
        new OpenPacInterceptor(protection).allowInteraction(stranger, WORLD, CLAIMED);
        assertEquals(1, protection.questions.size());
        assertSame(stranger, protection.questions.get(0)[0]);
        assertSame(WORLD, protection.questions.get(0)[1]);
        assertEquals(CLAIMED, protection.questions.get(0)[2]);
    }

    @Test
    void missingIntegrationsBlockNothing() {
        for (var interceptor : List.<BuildInterceptor>of(new FtbChunksInterceptor((FtbChunksInterceptor.Protection) null), new OpenPacInterceptor((OpenPacInterceptor.Protection) null))) {
            assertFalse(interceptor.isEnabled());
            assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
        }
    }

    // no bridge on this test's classpath, so findPlugin finds nothing
    @Test
    void entranceWithoutBridgesDisablesBoth() {
        for (var entrance : List.of(Fakes.of(Entrance.class, Map.of()), Fakes.of(ClientEntrance.class, Map.of()))) {
            assertFalse(new FtbChunksInterceptor(entrance).isEnabled());
            assertFalse(new OpenPacInterceptor(entrance).isEnabled());
        }
    }

    private static final class OpenPacServerPlugin implements OpenPacPlugin {

        final List<Server> servers = new ArrayList<>();

        @Override
        public boolean isBlockProtected(@Nonnull Server server, @Nonnull Player player, @Nonnull World world, @Nonnull BlockPosition blockPosition) {
            servers.add(server);
            return false;
        }

        @Override
        public OpenPacChunkClaimsManager getServerClaimManager(@Nonnull Server server) {
            throw new AssertionError("the claim owner alone does not decide (#226)");
        }

        @Override
        public String getId() {
            return "openpartiesandclaims";
        }

        @Override
        public void init() {
        }
    }

    // #226: a server claim with protection off allows building, whoever owns it
    @Test
    void serverFollowsOpenPacsDecisionForTheRunningServer() {
        var server = Fakes.of(Server.class, Map.of());
        var plugin = new OpenPacServerPlugin();
        var interceptor = new OpenPacInterceptor(entrance(Entrance.class, Map.of(OpenPacPlugin.class, plugin), "getServer", server));
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
        assertEquals(List.of(server), plugin.servers);
    }

    // the client cannot see what Open PAC allows; the server checks again
    @Test
    void clientLeavesOpenPacToTheServer() {
        var plugin = new OpenPacClientPlugin() {
            @Override
            public OpenPacChunkClaimsManager getClaimManager() {
                throw new AssertionError("a claim's owner is not enough to judge on the client");
            }

            @Override
            public String getId() {
                return "openpartiesandclaims";
            }

            @Override
            public void init() {
            }
        };
        var interceptor = new OpenPacInterceptor(entrance(ClientEntrance.class, Map.of(OpenPacClientPlugin.class, plugin, OpenPacPlugin.class, new OpenPacServerPlugin())));
        assertFalse(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    private static final class FtbChunksServerPlugin implements FtbChunksPlugin {

        final List<Object[]> questions = new ArrayList<>();

        @Override
        public boolean isBlockProtected(Player player, BlockPosition blockPosition) {
            questions.add(new Object[]{player, blockPosition});
            return false;
        }

        @Override
        public FtbChunkClaimsManager getClaimManager() {
            throw new AssertionError("the claiming team alone does not decide");
        }

        @Override
        public String getId() {
            return "ftbchunks";
        }

        @Override
        public void init() {
        }
    }

    // allies and a claim's protection settings decide too, so the server asks FTB Chunks itself
    @Test
    void serverFollowsFtbChunksDecision() {
        var plugin = new FtbChunksServerPlugin();
        var interceptor = new FtbChunksInterceptor(entrance(Entrance.class, Map.of(FtbChunksPlugin.class, plugin)));
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
        assertEquals(1, plugin.questions.size());
        assertEquals(CLAIMED, plugin.questions.get(0)[1]);
    }

    @Test
    void clientLeavesFtbChunksToTheServer() {
        var interceptor = new FtbChunksInterceptor(entrance(ClientEntrance.class, Map.of(FtbChunksPlugin.class, new FtbChunksServerPlugin())));
        assertFalse(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    private static <T extends Entrance> T entrance(Class<T> type, Map<Class<?>, Plugin> plugins, Object... answers) {
        var map = new java.util.HashMap<String, Object>();
        for (var i = 0; i < answers.length; i += 2) {
            map.put((String) answers[i], answers[i + 1]);
        }
        @SuppressWarnings("unchecked")
        var entrance = (T) java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getName().equals("findPlugin")) {
                return Optional.ofNullable(plugins.get((Class<?>) args[0]));
            }
            return method.invoke(Fakes.of(type, map), args);
        });
        return entrance;
    }

}
