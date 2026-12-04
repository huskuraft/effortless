package dev.huskuraft.effortless.building.interceptor;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.plugin.ftbchunks.FtbChunksPlugin;

public final class FtbChunksInterceptor implements BuildInterceptor {

    @FunctionalInterface
    public interface Protection {

        boolean isBlockProtected(Player player, BlockPosition blockPosition);

    }

    private final Protection protection;

    public FtbChunksInterceptor(
            Protection protection
    ) {
        this.protection = protection;
    }

    public FtbChunksInterceptor(
            Entrance entrance
    ) {
        if (entrance instanceof ClientEntrance) {
            // FTB Chunks only decides on the server, which checks every build
            this.protection = null;
        } else {
            this.protection = entrance.findPlugin(FtbChunksPlugin.class).<Protection>map(plugin -> plugin::isBlockProtected).orElse(null);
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
        return !protection.isBlockProtected(player, blockPosition);
    }
}
