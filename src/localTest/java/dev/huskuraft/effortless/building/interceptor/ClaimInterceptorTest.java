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
import dev.huskuraft.universal.api.core.ChunkPosition;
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
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbClaimedChunk;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacChunkClaim;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacChunkClaimsManager;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacClientPlugin;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacPlugin;

/**
 * The claim interceptors are where an FTB Chunks or Open PAC claim turns into "may this player build
 * here", through the plugin API. The bridges behind that API are checked against the real mods by
 * checkPluginApis; this covers the decision and the wiring on top.
 */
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

    // --- FTB Chunks: members of the claiming team may build ------------------------------------

    private record FtbClaim(Set<UUID> team) implements FtbClaimedChunk {

        @Override
        public boolean isTeamMember(UUID uuid) {
            return team.contains(uuid);
        }

        @Override
        public Object refs() {
            return this;
        }
    }

    /** Claims CLAIMED for OWNER's team and records every lookup. */
    private static final class FtbClaims implements FtbChunkClaimsManager {

        final List<Object[]> lookups = new ArrayList<>();

        @Override
        public FtbClaimedChunk get(@Nonnull World world, @Nonnull BlockPosition blockPosition) {
            lookups.add(new Object[]{world, blockPosition});
            return blockPosition.equals(CLAIMED) ? new FtbClaim(Set.of(OWNER, TEAMMATE)) : null;
        }
    }

    @Test
    void ftbChunksLetsTheClaimingTeamBuild() {
        var interceptor = new FtbChunksInterceptor(new FtbClaims());
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(OWNER), WORLD, CLAIMED));
        assertTrue(interceptor.allowInteraction(player(TEAMMATE), WORLD, CLAIMED));
    }

    @Test
    void ftbChunksStopsOthersInAClaim() {
        assertFalse(new FtbChunksInterceptor(new FtbClaims()).allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    @Test
    void ftbChunksAllowsUnclaimedLand() {
        assertTrue(new FtbChunksInterceptor(new FtbClaims()).allowInteraction(player(STRANGER), WORLD, WILD));
    }

    @Test
    void ftbChunksAsksAboutTheExactWorldAndBlock() {
        var claims = new FtbClaims();
        new FtbChunksInterceptor(claims).allowInteraction(player(STRANGER), WORLD, CLAIMED);
        assertEquals(1, claims.lookups.size());
        assertSame(WORLD, claims.lookups.get(0)[0]);
        assertEquals(CLAIMED, claims.lookups.get(0)[1]);
    }

    // --- Open PAC: only the claim's owner may build -------------------------------------------

    /**
     * Claims CLAIMED in the overworld for OWNER and records every lookup. Turning a block into its
     * chunk is the bridge's job, so the interceptor must use the block overload.
     */
    private static final class OpenPacClaims implements OpenPacChunkClaimsManager {

        final List<Object[]> lookups = new ArrayList<>();

        @Override
        public OpenPacChunkClaim get(@Nonnull ResourceLocation dimension, int x, int z) {
            throw new AssertionError("chunk coordinates are the bridge's to compute");
        }

        @Override
        public OpenPacChunkClaim get(@Nonnull ResourceLocation dimension, @Nonnull ChunkPosition chunkPosition) {
            throw new AssertionError("chunk coordinates are the bridge's to compute");
        }

        @Override
        public OpenPacChunkClaim get(@Nonnull ResourceLocation dimension, @Nonnull BlockPosition blockPosition) {
            lookups.add(new Object[]{dimension, blockPosition});
            return dimension == OVERWORLD && blockPosition.equals(CLAIMED) ? claim(OWNER) : null;
        }

        private static OpenPacChunkClaim claim(UUID owner) {
            return Fakes.of(OpenPacChunkClaim.class, Map.of("getPlayerId", owner));
        }
    }

    @Test
    void openPacLetsTheOwnerBuild() {
        var interceptor = new OpenPacInterceptor(new OpenPacClaims());
        assertTrue(interceptor.isEnabled());
        assertTrue(interceptor.allowInteraction(player(OWNER), WORLD, CLAIMED));
    }

    /** Open PAC claims belong to one player: a party member is not the owner. */
    @Test
    void openPacStopsEveryoneElseInAClaim() {
        var interceptor = new OpenPacInterceptor(new OpenPacClaims());
        assertFalse(interceptor.allowInteraction(player(TEAMMATE), WORLD, CLAIMED));
        assertFalse(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
    }

    @Test
    void openPacAllowsUnclaimedLand() {
        assertTrue(new OpenPacInterceptor(new OpenPacClaims()).allowInteraction(player(STRANGER), WORLD, WILD));
    }

    /** Open PAC keys claims by dimension id: the world's location, not its registry. */
    @Test
    void openPacAsksAboutTheWorldsDimensionAndBlock() {
        var claims = new OpenPacClaims();
        new OpenPacInterceptor(claims).allowInteraction(player(STRANGER), WORLD, CLAIMED);
        assertEquals(1, claims.lookups.size());
        assertSame(OVERWORLD, claims.lookups.get(0)[0]);
        assertEquals(CLAIMED, claims.lookups.get(0)[1]);
    }

    // --- without the mod, nothing is blocked ----------------------------------------------------

    @Test
    void missingIntegrationsBlockNothing() {
        for (var interceptor : List.<BuildInterceptor>of(new FtbChunksInterceptor((FtbChunkClaimsManager) null), new OpenPacInterceptor((OpenPacChunkClaimsManager) null))) {
            assertFalse(interceptor.isEnabled());
            assertTrue(interceptor.allowInteraction(player(STRANGER), WORLD, CLAIMED));
        }
    }

    /**
     * With no bridge on the classpath (this test's: only the plugin API is on it), the real
     * findPlugin finds nothing and both interceptors switch off, on either side.
     */
    @Test
    void entranceWithoutBridgesDisablesBoth() {
        for (var entrance : List.of(Fakes.of(Entrance.class, Map.of()), Fakes.of(ClientEntrance.class, Map.of()))) {
            assertFalse(new FtbChunksInterceptor(entrance).isEnabled());
            assertFalse(new OpenPacInterceptor(entrance).isEnabled());
        }
    }

    // --- which plugin each side asks ------------------------------------------------------------

    @Test
    void serverUsesTheServersOpenPacClaims() {
        var claims = new OpenPacClaims();
        var server = Fakes.of(Server.class, Map.of());
        var asked = new ArrayList<Server>();
        var plugin = new OpenPacPlugin() {
            @Override
            public OpenPacChunkClaimsManager getServerClaimManager(@Nonnull Server target) {
                asked.add(target);
                return claims;
            }

            @Override
            public String getId() {
                return "openpartiesandclaims";
            }

            @Override
            public void init() {
            }
        };
        var entrance = entrance(Entrance.class, Map.of(OpenPacPlugin.class, plugin), "getServer", server);
        assertSame(claims, new OpenPacInterceptor(entrance).getChunkClaimsManager());
        assertEquals(List.of(server), asked);
    }

    @Test
    void clientUsesTheClientsOpenPacClaims() {
        var claims = new OpenPacClaims();
        var plugin = new OpenPacClientPlugin() {
            @Override
            public OpenPacChunkClaimsManager getClaimManager() {
                return claims;
            }

            @Override
            public String getId() {
                return "openpartiesandclaims";
            }

            @Override
            public void init() {
            }
        };
        var entrance = entrance(ClientEntrance.class, Map.of(OpenPacClientPlugin.class, plugin));
        assertSame(claims, new OpenPacInterceptor(entrance).getChunkClaimsManager());
    }

    @Test
    void ftbChunksUsesThePluginsClaims() {
        var claims = new FtbClaims();
        var plugin = new FtbChunksPlugin() {
            @Override
            public FtbChunkClaimsManager getClaimManager() {
                return claims;
            }

            @Override
            public String getId() {
                return "ftbchunks";
            }

            @Override
            public void init() {
            }
        };
        assertSame(claims, new FtbChunksInterceptor(entrance(Entrance.class, Map.of(FtbChunksPlugin.class, plugin))).getChunkClaimsManager());
    }

    /** An entrance whose findPlugin answers from {@code plugins}, plus any extra method answers. */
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
