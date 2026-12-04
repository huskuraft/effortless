package dev.huskuraft.effortless.building.interceptor;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.plugin.openpac.OpenPacPlugin;

public final class OpenPacInterceptor implements BuildInterceptor {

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
            // a client cannot see a claim's protection options or parties (#226); the server checks every build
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
