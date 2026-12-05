package dev.huskuraft.effortless.building.interceptor;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacPlugin;

public final class OpenPacInterceptor implements BuildInterceptor {

    /** Whether Open PAC protects a block from a player. */
    @FunctionalInterface
    public interface Protection {

        boolean isBlockProtected(Player player, World world, BlockPosition blockPosition);

    }

    private final Protection protection;

    public OpenPacInterceptor(
            Protection protection
    ) {
        this.protection = protection;
    }

    public OpenPacInterceptor(
            Entrance entrance
    ) {
        if (entrance instanceof ClientEntrance) {
            // A client only sees who owns a claim, not the claim's protection options or the
            // owner's party and allies, so it cannot tell what Open PAC allows. Judging by owner
            // alone refused builds Open PAC permits, such as in server claims with protection
            // turned off (#226). The server checks every build again, so the client leaves it there.
            this.protection = null;
        } else {
            this.protection = entrance.findPlugin(OpenPacPlugin.class)
                    .<Protection>map(plugin -> (player, world, blockPosition) -> plugin.isBlockProtected(entrance.getServer(), player, world, blockPosition))
                    .orElse(null);
        }
    }

    @Override
    public boolean isEnabled() {
        return protection != null;
    }

    @Override
    public boolean allowInteraction(Player player, World world, BlockPosition blockPosition) {
        if (!isEnabled()) {
            return true;
        }
        return !protection.isBlockProtected(player, world, blockPosition);
    }
}
