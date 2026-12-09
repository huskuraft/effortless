package dev.huskuraft.effortless.building.config;

public record RenderConfig(
        boolean showBlockPreview,
        boolean showBuildTooltip,
        boolean showOtherPlayersBuild,
        boolean showOtherPlayersBuildTooltips,
        int maxRenderVolume,
        int maxRenderDistance
) {
    public static final int MAX_RENDER_VOLUME_DEFAULT = 4096;
    public static final int MAX_RENDER_VOLUME_MIN = 0;
    public static final int MAX_RENDER_VOLUME_MAX = 16384;

    public RenderConfig() {
        this(
                true,
                true,
                true,
                false,
                MAX_RENDER_VOLUME_DEFAULT,
                128
        );
    }

    public boolean showOtherPlayersBuildTooltips() {
        return false;
    }

    public static RenderConfig DEFAULT = new RenderConfig();

}
